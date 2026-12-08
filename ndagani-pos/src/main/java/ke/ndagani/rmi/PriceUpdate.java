package ke.ndagani.rmi;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/** A price change decided at head office. Immutable and Serializable so it can travel over RMI. */
public final class PriceUpdate implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int productId;
    private final BigDecimal newPrice;
    private final LocalDate effectiveDate;

    public PriceUpdate(int productId, BigDecimal newPrice, LocalDate effectiveDate) {
        if (productId <= 0) {
            throw new IllegalArgumentException("Product ID must be positive.");
        }
        if (newPrice == null || newPrice.signum() < 0) {
            throw new IllegalArgumentException("Updated price must be zero or greater.");
        }
        if (effectiveDate == null) {
            throw new IllegalArgumentException("Price update date is required.");
        }
        this.productId = productId;
        this.newPrice = newPrice;
        this.effectiveDate = effectiveDate;
    }

    public int getProductId() { return productId; }
    public BigDecimal getNewPrice() { return newPrice; }
    public LocalDate getEffectiveDate() { return effectiveDate; }

    @Override
    public String toString() {
        return "PriceUpdate[product=" + productId + ", price=" + newPrice + ", from=" + effectiveDate + "]";
    }
}
