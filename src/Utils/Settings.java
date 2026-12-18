package Utils;

import Models.ConnectionMySQL;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Configuracion del negocio guardada en la tabla settings (se edita desde la
 * pantalla Configuracion del sistema).
 */
public final class Settings {

    public static final String NAME = "business.name";
    public static final String ADDRESS = "business.address";
    public static final String PHONE = "business.phone";
    public static final String RFC = "business.rfc";
    public static final String FOOTER = "ticket.footer";
    public static final String PAPER = "ticket.paper_mm";
    public static final String IVA = "ticket.iva_percent";
    public static final String MIN_STOCK = "inventory.min_stock";
    public static final String EXPIRY_DAYS = "gym.expiry_warning_days";

    private static Map<String, String> cache;

    private Settings() {
    }

    public static synchronized void reload() {
        cache = null;
    }

    private static synchronized Map<String, String> all() {
        if (cache != null) {
            return cache;
        }
        Map<String, String> map = new HashMap<>();
        try (Connection conn = new ConnectionMySQL().getConnection();
             PreparedStatement pst = conn.prepareStatement("SELECT skey, svalue FROM settings");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString(1), rs.getString(2));
            }
        } catch (SQLException e) {
            System.err.println("No se pudo leer la configuracion: " + e.getMessage());
        }
        cache = map;
        return cache;
    }

    public static String get(String key, String def) {
        String v = all().get(key);
        return v == null || v.trim().isEmpty() ? def : v.trim();
    }

    public static int getInt(String key, int def) {
        try {
            return Integer.parseInt(get(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static void save(Map<String, String> values) throws SQLException {
        String sql = "INSERT INTO settings (skey, svalue) VALUES (?, ?) ON DUPLICATE KEY UPDATE svalue = VALUES(svalue)";
        try (Connection conn = new ConnectionMySQL().getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            for (Map.Entry<String, String> e : values.entrySet()) {
                pst.setString(1, e.getKey());
                pst.setString(2, e.getValue() == null ? "" : e.getValue().trim());
                pst.addBatch();
            }
            pst.executeBatch();
        }
        reload();
    }

    public static String businessName() {
        return get(NAME, Models.AppInfo.DEFAULT_BUSINESS);
    }

    public static String address() {
        return get(ADDRESS, "");
    }

    public static String phone() {
        return get(PHONE, "");
    }

    public static String rfc() {
        return get(RFC, "");
    }

    public static String footer() {
        return get(FOOTER, "Gracias por su preferencia");
    }

    public static int paperMm() {
        int mm = getInt(PAPER, 80);
        return mm < 48 ? 58 : Math.min(mm, 216);
    }

    public static BigDecimal ivaRate() {
        try {
            return new BigDecimal(get(IVA, "0"));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    public static int minStock() {
        return Math.max(0, getInt(MIN_STOCK, 5));
    }
}
