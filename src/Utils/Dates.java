package Utils;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Fechas en formato mexicano dd/mm/aaaa. */
public final class Dates {

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private Dates() {
    }

    /** Convierte "dd/mm/aaaa" (tambien acepta d/m/aaaa) a fecha, o null si no es valida. */
    public static LocalDate parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String[] p = text.trim().replace('-', '/').split("/");
        if (p.length != 3) {
            return null;
        }
        try {
            String norm = String.format("%02d/%02d/%04d", Integer.parseInt(p[0]), Integer.parseInt(p[1]),
                    Integer.parseInt(p[2]));
            return LocalDate.parse(norm, DAY);
        } catch (NumberFormatException | DateTimeParseException e) {
            return null;
        }
    }

    public static String format(LocalDate d) {
        return d == null ? "" : d.format(DAY);
    }

    public static String format(LocalDateTime d) {
        return d == null ? "" : d.format(DAY_TIME);
    }

    public static String format(java.sql.Timestamp t) {
        return t == null ? "" : format(t.toLocalDateTime());
    }

    public static String format(Date d) {
        return d == null ? "" : format(d.toLocalDate());
    }

    public static String today() {
        return format(LocalDate.now());
    }
}
