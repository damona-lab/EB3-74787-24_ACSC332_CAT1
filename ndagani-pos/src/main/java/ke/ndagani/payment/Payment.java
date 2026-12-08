package ke.ndagani.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import ke.ndagani.model.PaymentMethod;

/** A way of paying. The checkout holds a {@code Payment} reference and calls {@link #process(double)}. */
public abstract class Payment {

    /**
     * Takes payment for an amount.
     *
     * @param amount the amount due in KES (must be positive)
     * @return an immutable receipt
     * @throws IllegalArgumentException if the payment cannot cover the amount
     */
    public abstract Receipt process(double amount);

    /** @return which payment method this is (stored in sales.payment_method) */
    public abstract PaymentMethod method();

    /** Converts a double to a 2-decimal money value. */
    protected static BigDecimal money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    /** Rejects zero or negative amounts. */
    protected static void requirePositive(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("The amount due must be a valid amount greater than zero.");
        }
    }
}
