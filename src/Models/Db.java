package Models;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a datos con consultas parametrizadas (sin concatenar valores, a
 * prueba de inyeccion SQL). Cada llamada abre y cierra su conexion.
 */
public final class Db {

    private static final ConnectionMySQL CN = new ConnectionMySQL();

    private Db() {
    }

    /** Fecha y hora de esta computadora (no la del servidor MySQL). */
    public static java.sql.Timestamp now() {
        return java.sql.Timestamp.valueOf(java.time.LocalDateTime.now());
    }

    public static Connection connect() throws SQLException {
        return CN.getConnection();
    }

    public static void bind(PreparedStatement pst, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            pst.setObject(i + 1, params[i]);
        }
    }

    /** Filas como arreglos de objetos. */
    public static List<Object[]> query(String sql, Object... params) throws SQLException {
        try (Connection conn = connect()) {
            return query(conn, sql, params);
        }
    }

    public static List<Object[]> query(Connection conn, String sql, Object... params) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            bind(pst, params);
            try (ResultSet rs = pst.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                int n = md.getColumnCount();
                while (rs.next()) {
                    Object[] row = new Object[n];
                    for (int i = 0; i < n; i++) {
                        row[i] = rs.getObject(i + 1);
                    }
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    /** Primera fila o null. */
    public static Object[] one(String sql, Object... params) throws SQLException {
        List<Object[]> rows = query(sql, params);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public static int update(String sql, Object... params) throws SQLException {
        try (Connection conn = connect()) {
            return update(conn, sql, params);
        }
    }

    public static int update(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            bind(pst, params);
            return pst.executeUpdate();
        }
    }

    /** INSERT que devuelve la llave generada. */
    public static int insert(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement pst = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(pst, params);
            pst.executeUpdate();
            try (ResultSet keys = pst.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se obtuvo el folio generado");
                }
                return keys.getInt(1);
            }
        }
    }

    public static int insert(String sql, Object... params) throws SQLException {
        try (Connection conn = connect()) {
            return insert(conn, sql, params);
        }
    }

    /** Ejecuta varias operaciones en una sola transaccion. */
    public static <T> T transaction(Work<T> work) throws SQLException, BusinessException {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | BusinessException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    @FunctionalInterface
    public interface Work<T> {

        T run(Connection conn) throws SQLException, BusinessException;
    }
}
