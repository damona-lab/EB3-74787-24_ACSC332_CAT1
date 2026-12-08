package ke.ndagani.payment;

import java.math.BigDecimal;
import ke.ndagani.model.PaymentMethod;

/** M-Pesa: accepts only a 10-character transaction code (letters and digits), e.g. SLK4F7Q2XM. */
public class MpesaPayment extends Payment {
    private final String transactionCode;

    /**
     * @param transactionCode the code from the M-Pesa confirmation SMS
     * @throws IllegalArgumentException unless it is exactly 10 letters/digits
     */
    public MpesaPayment(String transactionCode) {
        String code = transactionCode == null ? "" : transactionCode.trim().toUpperCase();
        if (!code.matches("[A-Z0-9]{10}")) {
            throw new IllegalArgumentException("The M-Pesa transaction code must be exactly 10 letters or digits.");
        }
        this.transactionCode = code;
    }

    /** {@inheritDoc} The customer pays the exact amount, so the change is zero. */
    @Override
    public Receipt process(double amount) {
        requirePositive(amount);
        BigDecimal due = money(amount);
        return new Receipt(PaymentMethod.MPESA, due, due, BigDecimal.ZERO.setScale(2), transactionCode);
    }

    @Override
    public PaymentMethod method() { return PaymentMethod.MPESA; }
}
