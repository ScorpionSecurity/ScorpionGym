package Utils;

import java.awt.Component;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;

/**
 * Mensajes al usuario centralizados y traduccion de errores de base de datos
 * a textos comprensibles.
 */
public final class Dialogs {

    private static final Logger LOG = Logger.getLogger("Scorpion");

    private Dialogs() {
    }

    public static void info(String message) {
        JOptionPane.showMessageDialog(null, message, Models.AppInfo.NAME, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warning(String message) {
        JOptionPane.showMessageDialog(null, message, "Atencion", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(String message) {
        JOptionPane.showMessageDialog(null, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(String message) {
        return confirm(null, message);
    }

    public static boolean confirm(Component parent, String message) {
        int option = JOptionPane.showConfirmDialog(parent, message, "Confirmar",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return option == JOptionPane.YES_OPTION;
    }

    /**
     * Registra el error en el log y muestra un mensaje entendible.
     *
     * @param action lo que se intentaba hacer, p. ej. "registrar el cliente"
     */
    public static void dbError(String action, SQLException e) {
        LOG.log(Level.SEVERE, "Error al " + action, e);
        error("No fue posible " + action + ".\n" + describe(e));
    }

    public static String describe(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        switch (e.getErrorCode()) {
            case 1062:
                return "Ya existe un registro con ese dato (codigo, usuario o nombre duplicado).";
            case 1451:
                return "El registro tiene movimientos relacionados y no puede eliminarse. Puede desactivarlo en su lugar.";
            case 1452:
                return "El registro relacionado no existe.";
            case 3819:
                return "Un valor no cumple las reglas de la base de datos (por ejemplo, existencia negativa).";
            case 1045:
                return "Usuario o contraseña de MySQL incorrectos. Revise el archivo db.properties.";
            case 1054:
                return "La base de datos no esta actualizada. Vuelva a importar el archivo SQL del sistema.";
            case 1049:
                return "La base de datos no existe. Importe el archivo SQL que viene en la carpeta database.";
            default:
                if (state.startsWith("08")) {
                    return "No hay conexion con el servidor MySQL. Verifique que este encendido y la configuracion de db.properties.";
                }
                return "Detalle tecnico: " + e.getMessage();
        }
    }
}
