package ke.ndagani.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import ke.ndagani.model.PaymentMethod;
import ke.ndagani.util.Money;

/** Proof of payment. Immutable: final class, final fields, no setters. */
public final class Receipt {
    private final PaymentMethod method;
    private final BigDecimal amountDue;
    private final BigDecimal amountPaid;
    private final BigDecimal changeDue;
    private final String reference;
    private final LocalDateTime issuedAt;

    public Receipt(PaymentMethod method, BigDecimal amountDue, BigDecimal amountPaid, BigDecimal changeDue,
                   String reference) {
        this.method = method;
        this.amountDue = amountDue;
        this.amountPaid = amountPaid;
        this.changeDue = changeDue;
        this.reference = reference;
        this.issuedAt = LocalDateTime.now();
    }

    public PaymentMethod getMethod() { return method; }
    public BigDecimal getAmountDue() { return amountDue; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public BigDecimal getChangeDue() { return changeDue; }
    /** @return the M-Pesa transaction code, or "CASH" for cash sales */
    public String getReference() { return reference; }
    public LocalDateTime getIssuedAt() { return issuedAt; }

    @Override
    public String toString() {
        return "Ndagani Agrovet - Receipt\n"
                + "Time:     " + issuedAt.withNano(0).toString().replace('T', ' ') + "\n"
                + "Method:   " + method + (method == PaymentMethod.MPESA ? " (" + reference + ")" : "") + "\n"
                + "Total:    " + Money.format(amountDue) + "\n"
                + "Paid:     " + Money.format(amountPaid) + "\n"
                + "Change:   " + Money.format(changeDue);
    }
}
