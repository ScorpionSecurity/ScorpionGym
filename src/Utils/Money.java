package Utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Operaciones con importes. Se usa BigDecimal para evitar errores de redondeo
 * de double en los totales.
 */
public final class Money {

    private static final DecimalFormat FORMAT =
            new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));

    private Money() {
    }

    public static BigDecimal of(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal of(Object value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        if (value instanceof BigDecimal) {
            return ((BigDecimal) value).setScale(2, RoundingMode.HALF_UP);
        }
        return new BigDecimal(value.toString().trim().replace(",", "").replace("$", ""))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal subtotal(BigDecimal price, int quantity) {
        return price.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    public static String format(BigDecimal value) {
        synchronized (FORMAT) {
            return FORMAT.format(value);
        }
    }

    public static String format(double value) {
        return format(of(value));
    }
}
