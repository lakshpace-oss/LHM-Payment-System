package lhm.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Money helper. All amounts in the system are BigDecimal with 2 decimal places
 * (as stated in the A1 design notes) to avoid floating-point rounding errors.
 */
public final class Money {

    public static final BigDecimal ZERO = of("0.00");

    private Money() {
    }

    public static BigDecimal of(String amount) {
        return new BigDecimal(amount).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal round(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static boolean isNegative(BigDecimal amount) {
        return amount.compareTo(BigDecimal.ZERO) < 0;
    }

    public static String format(BigDecimal amount) {
        return "GBP " + round(amount).toPlainString();
    }
}
