package ke.ndagani.rmi;

import java.net.InetAddress;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import ke.ndagani.util.AppConfig;

/** Starts the head-office RMI server: registers the service in the RMI registry on port 1099. */
public class HeadOfficeServer {
    public static final int PORT = 1099;
    public static final String SERVICE_NAME = "HeadOfficeService";
    private static final int DEFAULT_SERVICE_PORT = 1100;

    private static Registry registry; // keep a reference so the registry is not garbage-collected
    private static HeadOfficeServiceImpl service; // keep the exported object alive

    public static void main(String[] args) {
        try {
            String defaultHost = InetAddress.getLocalHost().getHostAddress();
            String advertisedHost = AppConfig.get("headoffice.rmi.host", defaultHost);
            int servicePort = Integer.parseInt(AppConfig.get("headoffice.rmi.port",
                    String.valueOf(DEFAULT_SERVICE_PORT)));
            if (advertisedHost.isBlank() || servicePort < 1 || servicePort > 65535) {
                throw new IllegalStateException("Set a valid headoffice.rmi.host and port (1-65535).");
            }
            System.setProperty("java.rmi.server.hostname", advertisedHost);

            registry = openRegistry();
            if (serviceIsAlreadyRunning()) {
                System.out.println("Head Office service '" + SERVICE_NAME + "' is already running on port " + PORT + ".");
                return;
            }
            service = new HeadOfficeServiceImpl(servicePort);
            registry.rebind(SERVICE_NAME, service);
            System.out.println("Head Office service '" + SERVICE_NAME + "' ready on port " + PORT
                    + " (service port " + servicePort + ", advertised host " + advertisedHost
                    + "). Press Ctrl+C to stop.");
        } catch (Exception e) {
            throw new IllegalStateException("Could not start the Head Office RMI service: "
                    + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()), e);
        }
    }

    /** Reuses an existing local registry when port 1099 is already serving RMI. */
    private static Registry openRegistry() throws RemoteException {
        try {
            return LocateRegistry.createRegistry(PORT);
        } catch (RemoteException createFailure) {
            Registry existing = LocateRegistry.getRegistry(PORT);
            try {
                existing.list(); // verify that a real registry is listening, not an unrelated process
                return existing;
            } catch (RemoteException notARegistry) {
                createFailure.addSuppressed(notARegistry);
                throw createFailure;
            }
        }
    }

    private static boolean serviceIsAlreadyRunning() {
        try {
            HeadOfficeService existing = (HeadOfficeService) registry.lookup(SERVICE_NAME);
            existing.getPriceUpdates(); // verify the bound stub responds before treating it as active
            return true;
        } catch (NotBoundException | RemoteException | ClassCastException e) {
            return false;
        }
    }
}
