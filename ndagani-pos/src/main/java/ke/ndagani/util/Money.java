package ke.ndagani.util;

import java.math.BigDecimal;
import java.util.Locale;

/** Formats money amounts the way the shop displays them, e.g. {@code KES 1,250.00}. */
public final class Money {
    private Money() { }

    /**
     * Formats an amount as Kenya shillings with thousands separators and two decimals.
     *
     * @param amount the amount to format (null is treated as zero)
     * @return text such as {@code KES 1,250.00}
     */
    public static String format(BigDecimal amount) {
        return String.format(Locale.US, "KES %,.2f", amount == null ? BigDecimal.ZERO : amount);
    }
}
