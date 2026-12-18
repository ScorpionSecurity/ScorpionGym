package Main;

import Controllers.LoginController;
import Utils.Theme;
import Views.LoginView;
import javax.swing.SwingUtilities;

/** Punto de entrada. */
public class App {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.apply();
            new LoginController(new LoginView()).show();
        });
    }
}
