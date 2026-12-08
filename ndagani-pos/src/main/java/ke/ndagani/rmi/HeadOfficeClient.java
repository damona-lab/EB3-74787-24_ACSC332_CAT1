package ke.ndagani.rmi;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import ke.ndagani.util.AppConfig;

/** Looks up the head-office service. Host and port come from db.properties. */
public final class HeadOfficeClient {
    static {
        // Do not let an unreachable head office freeze the sync for minutes.
        System.setProperty("sun.rmi.transport.tcp.handshakeTimeout", "5000");
        System.setProperty("sun.rmi.transport.tcp.responseTimeout", "10000");
        System.setProperty("sun.rmi.transport.proxy.connectTimeout", "5000");
    }

    private HeadOfficeClient() { }

    /**
     * Connects to the RMI registry and returns the remote service.
     *
     * @return a stub for the head-office service
     * @throws RemoteException   if head office cannot be reached
     * @throws NotBoundException if the registry is up but the service is not registered
     */
    public static HeadOfficeService connect() throws RemoteException, NotBoundException {
        String host = AppConfig.get("headoffice.host", "localhost");
        int port;
        try {
            port = Integer.parseInt(AppConfig.get("headoffice.port", "1099"));
        } catch (NumberFormatException e) {
            throw new IllegalStateException("headoffice.port in db.properties must be a number from 1 to 65535.", e);
        }
        if (host.isBlank() || port < 1 || port > 65535) {
            throw new IllegalStateException("Set a valid headoffice.host and a port from 1 to 65535 in db.properties.");
        }
        Registry registry = LocateRegistry.getRegistry(host, port);
        return (HeadOfficeService) registry.lookup(HeadOfficeServer.SERVICE_NAME);
    }
}
