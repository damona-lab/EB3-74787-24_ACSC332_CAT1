package ke.ndagani.dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ke.ndagani.model.Product;
import ke.ndagani.model.ReportRow;
import ke.ndagani.model.Sale;
import ke.ndagani.model.SaleItem;

/** Data access for sales and sale_items. */
public interface SaleDao {
    /**
     * Saves a sale atomically: inserts the sales row, inserts every sale_items row and reduces the stock
     * of each product, all in ONE transaction. It commits only if every step succeeds and rolls back
     * (leaving the database untouched) if any product has less stock than the quantity sold.
     *
     * @param sale  the sale header
     * @param items the lines of the sale (at least one)
     * @return the generated sale_id
     * @throws InsufficientStockException if any product has less stock than requested (transaction rolled back)
     * @throws DaoException               on any other database failure (transaction rolled back)
     */
    int saveSale(Sale sale, List<SaleItem> items) throws DaoException;

    /**
     * Adds up everything sold on a date.
     *
     * @param date the calendar day
     * @return the sum of sales.total for that day (zero if none)
     * @throws DaoException on database failure
     */
    BigDecimal totalForDate(LocalDate date) throws DaoException;
  
    /**
     * Quantity sold and amount earned for one product on one day.
     *
     * @param date    the calendar day
     * @param product the product to report on
     * @return a report row (zeros if the product did not sell)
     * @throws DaoException on database failure
     */
    ReportRow dailyReportFor(LocalDate date, Product product) throws DaoException;

    /**
     * Counts the sales rows (used by the smoke test to prove a rollback left nothing behind).
     *
     * @return number of rows in the sales table
     * @throws DaoException on database failure
     */
    int countSales() throws DaoException;
}
