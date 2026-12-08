package ke.ndagani.payment;

import java.math.BigDecimal;
import ke.ndagani.model.PaymentMethod;

/** Cash: the customer hands over an amount and receives change. */
public class CashPayment extends Payment {
    private final double amountTendered;

    /** @param amountTendered the cash handed over by the customer */
    public CashPayment(double amountTendered) {
        if (!Double.isFinite(amountTendered) || amountTendered < 0) {
            throw new IllegalArgumentException("Cash tendered must be a valid non-negative amount.");
        }
        this.amountTendered = amountTendered;
    }

    /** {@inheritDoc} Computes the change due; fails if less cash was tendered than the amount due. */
    @Override
    public Receipt process(double amount) {
        requirePositive(amount);
        BigDecimal due = money(amount);
        BigDecimal paid = money(amountTendered);
        if (paid.compareTo(due) < 0) {
            throw new IllegalArgumentException("Cash tendered is less than the amount due.");
        }
        return new Receipt(PaymentMethod.CASH, due, paid, paid.subtract(due), "CASH");
    }

    @Override
    public PaymentMethod method() { return PaymentMethod.CASH; }
}
