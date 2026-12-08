package ke.ndagani.model;

import java.math.BigDecimal;

/** One line of a sale (the sale_items table). */
public final class SaleItem {
    private final int productId;
    private final int quantity;
    private final BigDecimal lineTotal;

    public SaleItem(int productId, int quantity, BigDecimal lineTotal) {
        this.productId = productId;
        this.quantity = quantity;
        this.lineTotal = lineTotal;
    }

    public int getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getLineTotal() { return lineTotal; }
}
