package ke.ndagani.dao;

/** Thrown by {@link SaleDao#saveSale} when a product has less stock than the quantity sold. */
public class InsufficientStockException extends DaoException {
    private static final long serialVersionUID = 1L;

    public InsufficientStockException(String message) { super(message); }
}
