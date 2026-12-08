package ke.ndagani.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** The header row of a sale (the sales table). Line items are passed separately as {@link SaleItem}s. */
public final class Sale {
    private int saleId;
    private final int userId;
    private final LocalDateTime saleTime;
    private final PaymentMethod paymentMethod;
    private final String mpesaCode;
    private final BigDecimal total;

    public Sale(int userId, LocalDateTime saleTime, PaymentMethod paymentMethod, String mpesaCode, BigDecimal total) {
        this.userId = userId;
        this.saleTime = saleTime;
        this.paymentMethod = paymentMethod;
        this.mpesaCode = mpesaCode;
        this.total = total;
    }

    public int getSaleId() { return saleId; }
    public void setSaleId(int saleId) { this.saleId = saleId; }
    public int getUserId() { return userId; }
    public LocalDateTime getSaleTime() { return saleTime; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getMpesaCode() { return mpesaCode; }
    public BigDecimal getTotal() { return total; }
}
