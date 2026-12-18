package Controllers;

import Models.Session;
import Models.UsersDao;
import Utils.Dialogs;
import Views.ProfilePanel;

public class ProfileController implements Refreshable {

    private final ProfilePanel v;
    private final UsersDao dao = new UsersDao();

    public ProfileController(ProfilePanel v) {
        this.v = v;
        v.btn_prof_change.addActionListener(e -> change());
    }

    @Override
    public void refresh() {
        v.lbl_prof_name.setText(Session.getFullName());
        v.lbl_prof_user.setText(Session.getUser() == null ? "" : Session.getUser().getUsername());
        v.lbl_prof_role.setText(Session.getRole());
        v.txt_prof_current.setText("");
        v.txt_prof_new.setText("");
        v.txt_prof_confirm.setText("");
    }

    private void change() {
        String cur = String.valueOf(v.txt_prof_current.getPassword());
        String nw = String.valueOf(v.txt_prof_new.getPassword());
        String cf = String.valueOf(v.txt_prof_confirm.getPassword());
        if (cur.isEmpty() || nw.isEmpty()) {
            Dialogs.warning("Escriba su contraseña actual y la nueva.");
            return;
        }
        if (nw.length() < 6) {
            Dialogs.warning("La nueva contraseña debe tener al menos 6 caracteres.");
            return;
        }
        if (!nw.equals(cf)) {
            Dialogs.warning("La confirmación no coincide con la nueva contraseña.");
            return;
        }
        if (dao.changePassword(Session.getId(), cur, nw)) {
            refresh();
            Dialogs.info("Contraseña actualizada.");
        }
    }
}
