package Controllers;

import Models.Session;
import Models.User;
import Models.UsersDao;
import Utils.Dialogs;
import Utils.TableUtil;
import Utils.Theme;
import Utils.Validator;
import Views.UsersPanel;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.table.DefaultTableModel;

public class UsersController implements Refreshable {

    private final UsersPanel v;
    private final UsersDao dao = new UsersDao();
    private int currentId = 0;

    public UsersController(UsersPanel v) {
        this.v = v;
        TableUtil.styleWith(v.tbl_users, (t, r) -> "Inactivo".equals(t.getValueAt(r, 6)) ? Theme.ROW_DANGER : null);
        TableUtil.widths(v.tbl_users, 50, 220, 120, 120, 120, 200, 80);
        v.btn_user_save.addActionListener(e -> save());
        v.btn_user_delete.addActionListener(e -> delete());
        v.btn_user_clear.addActionListener(e -> clear());
        v.txt_user_search.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                load();
            }
        });
        v.tbl_users.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                select();
            }
        });
        clear();
    }

    @Override
    public void refresh() {
        load();
    }

    private void load() {
        DefaultTableModel m = TableUtil.clear(v.tbl_users);
        for (User u : dao.list(v.txt_user_search.getText())) {
            m.addRow(new Object[]{u.getId(), u.getFullName(), u.getUsername(), u.getRole(), u.getPhone(),
                u.getEmail(), u.isActive() ? "Activo" : "Inactivo"});
        }
    }

    private void select() {
        int row = v.tbl_users.getSelectedRow();
        if (row < 0) {
            return;
        }
        for (User u : dao.list(String.valueOf(v.tbl_users.getValueAt(row, 2)))) {
            if (u.getId() == Integer.parseInt(v.tbl_users.getValueAt(row, 0).toString())) {
                currentId = u.getId();
                v.txt_user_id.setText(String.valueOf(u.getId()));
                v.txt_user_name.setText(u.getFullName());
                v.txt_user_username.setText(u.getUsername());
                v.txt_user_password.setText("");
                v.cmb_user_role.setSelectedItem(u.getRole());
                v.txt_user_phone.setText(u.getPhone());
                v.txt_user_email.setText(u.getEmail());
                v.chk_user_active.setSelected(u.isActive());
            }
        }
    }

    private void clear() {
        currentId = 0;
        v.txt_user_id.setText("Nuevo");
        v.txt_user_name.setText("");
        v.txt_user_username.setText("");
        v.txt_user_password.setText("");
        v.cmb_user_role.setSelectedIndex(v.cmb_user_role.getItemCount() > 1 ? 1 : 0);
        v.txt_user_phone.setText("");
        v.txt_user_email.setText("");
        v.chk_user_active.setSelected(true);
        v.tbl_users.clearSelection();
        v.txt_user_name.requestFocusInWindow();
    }

    private void save() {
        String name = Validator.text(v.txt_user_name);
        String username = Validator.text(v.txt_user_username);
        String pass = String.valueOf(v.txt_user_password.getPassword());
        if (name.isEmpty() || username.isEmpty()) {
            Dialogs.warning("El nombre y el usuario son obligatorios.");
            return;
        }
        if (username.contains(" ")) {
            Dialogs.warning("El usuario no puede contener espacios.");
            return;
        }
        if (currentId == 0 && pass.isEmpty()) {
            Dialogs.warning("Escriba una contraseña para el usuario nuevo.");
            return;
        }
        if (!pass.isEmpty() && pass.length() < 6) {
            Dialogs.warning("La contraseña debe tener al menos 6 caracteres.");
            return;
        }
        String email = Validator.text(v.txt_user_email);
        if (!email.isEmpty() && !Validator.isEmail(email)) {
            Dialogs.warning("El correo electrónico no es válido.");
            return;
        }
        String role = String.valueOf(v.cmb_user_role.getSelectedItem());
        boolean active = v.chk_user_active.isSelected();
        if (currentId != 0 && (!Session.ROLE_ADMIN.equals(role) || !active) && dao.countActiveAdmins(currentId) == 0) {
            Dialogs.warning("Debe quedar al menos un Administrador activo.");
            return;
        }
        User u = new User();
        u.setId(currentId);
        u.setFullName(name);
        u.setUsername(username);
        u.setPassword(pass);
        u.setRole(role);
        u.setPhone(Validator.text(v.txt_user_phone));
        u.setEmail(email);
        u.setActive(active);
        if (dao.save(u)) {
            Dialogs.info("Usuario guardado.");
            clear();
            load();
        }
    }

    private void delete() {
        if (currentId == 0) {
            Dialogs.warning("Seleccione un usuario de la tabla.");
            return;
        }
        if (currentId == Session.getId()) {
            Dialogs.warning("No puede eliminar el usuario con el que inició sesión.");
            return;
        }
        if (dao.countActiveAdmins(currentId) == 0 && Session.ROLE_ADMIN.equals(v.cmb_user_role.getSelectedItem())) {
            Dialogs.warning("No puede eliminar al único Administrador.");
            return;
        }
        if (Dialogs.confirm("¿Eliminar al usuario " + v.txt_user_name.getText() + "?\n"
                + "Si ya registró movimientos, mejor desmarque \"Activo\".") && dao.delete(currentId)) {
            clear();
            load();
        }
    }
}
