package ke.ndagani.rmi;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Head-office implementation. Price updates are read from price-updates.csv on every call (so you can
 * edit the file during a demo); daily totals received from shops are printed and appended to daily-totals.csv.
 */
public class HeadOfficeServiceImpl extends UnicastRemoteObject implements HeadOfficeService {
    private static final long serialVersionUID = 1L;
    private static final Path UPDATES_FILE = resolveFile("price.updates", "price-updates.csv");
    private static final Path TOTALS_FILE = resolveTotalsFile();

    public HeadOfficeServiceImpl() throws RemoteException {
        this(0);
    }

    /** Exports the remote service on the supplied port (zero chooses an available port). */
    public HeadOfficeServiceImpl(int exportPort) throws RemoteException {
        super(exportPort);
    }

    /** {@inheritDoc} */
    @Override
    public List<PriceUpdate> getPriceUpdates() throws RemoteException {
        List<PriceUpdate> updates = new ArrayList<>();
        if (Files.exists(UPDATES_FILE) && !Files.isReadable(UPDATES_FILE)) {
            throw new RemoteException("Head office cannot read its price list: " + UPDATES_FILE);
        }
        if (Files.isReadable(UPDATES_FILE)) {
            try (BufferedReader in = Files.newBufferedReader(UPDATES_FILE, StandardCharsets.UTF_8)) {
                String line;
                while ((line = in.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] f = line.split(",", -1);
                    try {
                        if (f.length < 2 || f.length > 3) {
                            throw new IllegalArgumentException("Expected productId,price[,effectiveDate]");
                        }
                        LocalDate from = f.length > 2 ? LocalDate.parse(f[2].trim()) : LocalDate.now();
                        updates.add(new PriceUpdate(Integer.parseInt(f[0].trim()), new BigDecimal(f[1].trim()), from));
                    } catch (IllegalArgumentException | DateTimeParseException e) {
                        System.err.println("Skipping invalid price update in " + UPDATES_FILE + ": " + line
                                + " (" + e.getMessage() + ")");
                    }
                }
            } catch (IOException e) {
                throw new RemoteException("Head office could not read its price list: " + e.getMessage(), e);
            }
        }
        System.out.println("[" + LocalDateTime.now().withNano(0) + "] Sent " + updates.size() + " price update(s)");
        return Collections.unmodifiableList(updates);
    }

    /** {@inheritDoc} */
    @Override
    public void submitDailyTotal(String branchCode, LocalDate date, BigDecimal total) throws RemoteException {
        if (branchCode == null || !branchCode.matches("[A-Za-z0-9_-]{1,30}") || date == null
                || total == null || total.signum() < 0) {
            throw new IllegalArgumentException("Invalid daily total submission");
        }
        String line = LocalDateTime.now().withNano(0) + "," + branchCode + "," + date + ","
                + total.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        System.out.println("[head office] Daily total received: " + line);
        try {
            Files.writeString(TOTALS_FILE, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new RemoteException("Head office could not record the total: " + e.getMessage(), e);
        }
    }

    private static Path resolveTotalsFile() {
        String configured = System.getProperty("daily.totals");
        if (configured != null && !configured.isBlank()) {
            return resolveFile("daily.totals", "daily-totals.csv");
        }
        return UPDATES_FILE.getParent().resolve("daily-totals.csv").normalize();
    }

    /** Finds configured or project data files even when an IDE starts the app from another folder. */
    private static Path resolveFile(String property, String defaultName) {
        String configured = System.getProperty(property);
        Path requested = Paths.get(configured == null || configured.isBlank() ? defaultName : configured);
        if (requested.isAbsolute()) {
            return requested.normalize();
        }

        for (Path root : searchRoots()) {
            Path candidate = root.resolve(requested).normalize();
            if (Files.exists(candidate)) {
                return candidate;
            }
        }
        return Paths.get("").toAbsolutePath().resolve(requested).normalize();
    }

    private static Set<Path> searchRoots() {
        Set<Path> roots = new LinkedHashSet<>();
        addParents(roots, Paths.get("").toAbsolutePath().normalize());
        try {
            Path codeLocation = Paths.get(HeadOfficeServiceImpl.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI()).toAbsolutePath().normalize();
            if (Files.isRegularFile(codeLocation)) {
                codeLocation = codeLocation.getParent();
            }
            addParents(roots, codeLocation);
        } catch (URISyntaxException | SecurityException | NullPointerException ignored) {
            // The working-directory search above still applies.
        }
        return roots;
    }

    private static void addParents(Set<Path> roots, Path start) {
        for (Path dir = start; dir != null; dir = dir.getParent()) {
            roots.add(dir);
        }
    }
}
