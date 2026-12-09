package ke.ndagani.rmi;

import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

/** The remote interface of the Chuka head office, reached through Java RMI. */
public interface HeadOfficeService extends Remote {

    /**
     * Returns the price changes decided at head office that the shop should apply.
     *
     * @return the pending price updates (never null)
     * @throws RemoteException if the call fails
     */
    List<PriceUpdate> getPriceUpdates() throws RemoteException;

    /**
     * Sends the shop's sales total for a day to head office.
     *
     * @param branchCode which shop is reporting
     * @param date       the day the total is for
     * @param total      the total sales in KES
     * @throws RemoteException if the call fails
     */
    void submitDailyTotal(String branchCode, LocalDate date, BigDecimal total) throws RemoteException;
}
