package Controllers;

import Models.Session;
import Models.User;
import Models.UsersDao;
import Utils.Dialogs;
import Utils.Theme;
import Views.LoginView;
import java.awt.Cursor;
import java.sql.SQLException;
import java.util.Arrays;

public class LoginController {

    private static final int MAX_ATTEMPTS = 5;

    private final LoginView view;
    private final UsersDao dao = new UsersDao();
    private int failed = 0;

    public LoginController(LoginView view) {
        this.view = view;
        Theme.button(view.btn_login, Theme.ACCENT);
        view.btn_login.addActionListener(e -> login());
        view.txt_user.addActionListener(e -> view.txt_password.requestFocusInWindow());
        view.txt_password.addActionListener(e -> login());
        view.getRootPane().setDefaultButton(view.btn_login);
        MainController.setIcons(view);
        view.lbl_app.setText(Models.AppInfo.NAME);
        view.setLocationRelativeTo(null);
    }

    public void show() {
        view.setVisible(true);
        view.txt_user.requestFocusInWindow();
    }

    private void login() {
        String user = view.txt_user.getText().trim();
        char[] chars = view.txt_password.getPassword();
        String pass = String.valueOf(chars);
        Arrays.fill(chars, '\0');
        view.lbl_message.setText("");
        if (user.isEmpty() || pass.isEmpty()) {
            view.lbl_message.setText("Escriba su usuario y su contraseña.");
            return;
        }
        if (failed >= MAX_ATTEMPTS) {
            view.lbl_message.setText("Demasiados intentos. Cierre y vuelva a abrir el programa.");
            return;
        }
        view.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            User u = dao.login(user, pass);
            if (u == null) {
                failed++;
                view.txt_password.setText("");
                view.txt_password.requestFocusInWindow();
                view.lbl_message.setText("Usuario o contraseña incorrectos (" + (MAX_ATTEMPTS - failed) + " intentos restantes).");
                return;
            }
            Session.start(u);
            MainController.open();
            view.dispose();
        } catch (SQLException ex) {
            Dialogs.dbError("iniciar sesion", ex);
        } finally {
            view.setCursor(Cursor.getDefaultCursor());
        }
    }
}
