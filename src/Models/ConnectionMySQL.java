package Models;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Fabrica de conexiones a MySQL.
 *
 * Los datos de conexion se leen de un archivo {@code db.properties}. Se busca
 * primero en la carpeta desde la que se ejecuta el programa y despues dentro
 * del classpath. Si no existe, se usan los valores por defecto.
 *
 * Cada llamada a {@link #getConnection()} devuelve una conexion nueva que el
 * llamador debe cerrar (idealmente con try-with-resources).
 */
public class ConnectionMySQL {

    private static final String CONFIG_FILE = "db.properties";

    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DATABASE = AppInfo.DATABASE;
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private static Properties config;

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("No se encontro el driver de MySQL (mysql-connector-j): " + e.getMessage());
        }
    }

    private static synchronized Properties loadConfig() {
        if (config != null) {
            return config;
        }
        Properties props = new Properties();
        Path external = Paths.get(CONFIG_FILE);
        try {
            if (Files.exists(external)) {
                try (InputStream in = new FileInputStream(external.toFile())) {
                    props.load(in);
                }
            } else {
                try (InputStream in = ConnectionMySQL.class.getResourceAsStream("/" + CONFIG_FILE)) {
                    if (in != null) {
                        props.load(in);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("No se pudo leer " + CONFIG_FILE + ", se usaran valores por defecto: " + e.getMessage());
        }
        config = props;
        return config;
    }

    private static String buildUrl(Properties p) {
        String host = p.getProperty("db.host", DEFAULT_HOST).trim();
        String port = p.getProperty("db.port", DEFAULT_PORT).trim();
        String database = p.getProperty("db.name", DEFAULT_DATABASE).trim();
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true"
                + "&characterEncoding=UTF-8";
    }

    /**
     * Abre una conexion nueva.
     *
     * @return conexion abierta (nunca null)
     * @throws SQLException si no es posible conectarse al servidor
     */
    public Connection getConnection() throws SQLException {
        Properties p = loadConfig();
        String user = p.getProperty("db.user", DEFAULT_USER).trim();
        String password = p.getProperty("db.password", DEFAULT_PASSWORD);
        return DriverManager.getConnection(buildUrl(p), user, password);
    }
}
