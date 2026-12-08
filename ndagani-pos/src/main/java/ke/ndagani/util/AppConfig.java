package ke.ndagani.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Loads {@code db.properties}. An explicit {@code -Ddb.properties=...} path takes precedence; otherwise,
 * the working directory and application location are searched up their parent folders before checking
 * the classpath. This lets IDE launches find the project config even when their working directory differs.
 */
public final class AppConfig {
    private static Properties props;

    private AppConfig() { }

    /**
     * Returns the loaded settings, reading the file on first use.
     *
     * @return the properties from db.properties
     * @throws IllegalStateException if the file cannot be found or read
     */
    public static synchronized Properties properties() {
        if (props == null) {
            Properties p = new Properties();
            try {
                Path file = findConfigFile();
                if (file != null) {
                    try (InputStream in = new FileInputStream(file.toFile())) {
                        p.load(in);
                    }
                } else {
                    try (InputStream in = AppConfig.class.getResourceAsStream("/db.properties")) {
                        if (in == null) {
                            throw new IllegalStateException("db.properties not found. Put it in the project folder "
                                    + "or pass -Ddb.properties=<path>.");
                        }
                        p.load(in);
                    }
                }
            } catch (IOException | IllegalArgumentException e) {
                throw new IllegalStateException("Cannot read db.properties: " + e.getMessage(), e);
            }
            props = p;
        }
        return props;
    }

    private static Path findConfigFile() {
        String configuredPath = System.getProperty("db.properties");
        if (configuredPath != null && !configuredPath.isBlank()) {
            Path explicit = Paths.get(configuredPath).toAbsolutePath().normalize();
            if (!Files.isRegularFile(explicit)) {
                throw new IllegalStateException("Configured db.properties file does not exist: " + explicit);
            }
            return explicit;
        }

        Path found = findInParents(Paths.get("").toAbsolutePath().normalize());
        if (found != null) {
            return found;
        }

        try {
            Path codeLocation = Paths.get(AppConfig.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI()).toAbsolutePath().normalize();
            if (Files.isRegularFile(codeLocation)) {
                codeLocation = codeLocation.getParent(); // packaged jar: search from its containing folder
            }
            found = findInParents(codeLocation);
            if (found != null) {
                return found;
            }
        } catch (URISyntaxException | SecurityException | NullPointerException ignored) {
            // The classpath resource fallback below still works in restricted runtimes.
        }
        return null;
    }

    private static Path findInParents(Path start) {
        for (Path dir = start; dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve("db.properties");
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Reads one setting.
     *
     * @param key          the property name
     * @param defaultValue value used when the key is missing
     * @return the trimmed value
     */
    public static String get(String key, String defaultValue) {
        return properties().getProperty(key, defaultValue).trim();
    }
}
