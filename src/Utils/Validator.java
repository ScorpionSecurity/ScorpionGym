package Utils;

import java.math.BigDecimal;
import java.util.regex.Pattern;
import javax.swing.text.JTextComponent;

/**
 * Validaciones de entrada para los formularios.
 */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+()\\- ]{7,20}$");

    private Validator() {
    }

    public static String text(JTextComponent field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean anyBlank(JTextComponent... fields) {
        for (JTextComponent f : fields) {
            if (isBlank(f.getText())) {
                return true;
            }
        }
        return false;
    }

    /** Entero positivo (mayor que cero) o null si no es valido. */
    public static Integer positiveInt(String value) {
        try {
            int n = Integer.parseInt(value.trim());
            return n > 0 ? n : null;
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }

    /** Importe mayor que cero con hasta 2 decimales, o null si no es valido. */
    public static BigDecimal positiveMoney(String value) {
        try {
            BigDecimal n = new BigDecimal(value.trim().replace(",", ""));
            if (n.signum() <= 0 || n.scale() > 2) {
                return null;
            }
            return n;
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }

    public static boolean isEmail(String value) {
        return value != null && EMAIL.matcher(value.trim()).matches();
    }

    public static boolean isPhone(String value) {
        return value != null && PHONE.matcher(value.trim()).matches();
    }
}
