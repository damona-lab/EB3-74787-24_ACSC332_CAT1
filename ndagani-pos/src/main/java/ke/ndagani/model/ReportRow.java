package ke.ndagani.model;

import java.math.BigDecimal;

/** One row of the daily sales report: what one product sold on one day. */
public final class ReportRow {
    private final String productName;
    private final String category;
    private final int quantitySold;
    private final BigDecimal amountEarned;

    public ReportRow(String productName, String category, int quantitySold, BigDecimal amountEarned) {
        this.productName = productName;
        this.category = category;
        this.quantitySold = quantitySold;
        this.amountEarned = amountEarned;
    }

    public String getProductName() { return productName; }
    public String getCategory() { return category; }
    public int getQuantitySold() { return quantitySold; }
    public BigDecimal getAmountEarned() { return amountEarned; }
}
