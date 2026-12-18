package Controllers;

import Models.Member;
import Models.MembersDao;
import Utils.Dates;
import Utils.Dialogs;
import Utils.Settings;
import Utils.TableUtil;
import Utils.Theme;
import Utils.Validator;
import Views.MembersPanel;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import javax.swing.table.DefaultTableModel;

public class MembersController implements Refreshable {

    private final MembersPanel v;
    private final MembersDao dao = new MembersDao();
    private int currentId = 0;

    public MembersController(MembersPanel v) {
        this.v = v;
        TableUtil.styleWith(v.tbl_members, (t, r) -> {
            Object s = t.getValueAt(r, 6);
            if (Member.VIGENTE.equals(s)) {
                return Theme.ROW_SUCCESS;
            }
            if (Member.POR_VENCER.equals(s)) {
                return Theme.ROW_WARNING;
            }
            return "Inactivo".equals(s) ? Theme.STRIPE : Theme.ROW_DANGER;
        }, 0, 5);
        TableUtil.widths(v.tbl_members, 60, 300, 130, 170, 100, 70, 120);
        v.btn_mem_save.addActionListener(e -> save());
        v.btn_mem_delete.addActionListener(e -> delete());
        v.btn_mem_clear.addActionListener(e -> clear());
        v.btn_mem_charge.addActionListener(e -> {
            if (currentId == 0) {
                Dialogs.warning("Seleccione o guarde primero al socio.");
                return;
            }
            MainController.chargeMembership(currentId);
        });
        v.cmb_mem_filter.addActionListener(e -> load());
        v.txt_mem_search.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                load();
            }
        });
        v.tbl_members.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Integer id = TableUtil.selectedId(v.tbl_members);
                if (id != null) {
                    select(id);
                    if (e.getClickCount() == 2) {
                        MainController.chargeMembership(id);
                    }
                }
            }
        });
    }

    @Override
    public void refresh() {
        if (currentId == 0) {
            clear();
        }
        load();
    }

    private void load() {
        int warn = Settings.getInt(Settings.EXPIRY_DAYS, 5);
        int filter = v.cmb_mem_filter.getSelectedIndex();
        DefaultTableModel m = TableUtil.clear(v.tbl_members);
        for (Member x : dao.list(v.txt_mem_search.getText())) {
            String status = x.active ? x.status(warn) : "Inactivo";
            if ((filter == 1 && !Member.VIGENTE.equals(status)) || (filter == 2 && !Member.POR_VENCER.equals(status))
                    || (filter == 3 && !(Member.VENCIDA.equals(status) || Member.SIN.equals(status)))) {
                continue;
            }
            Long days = x.daysLeft();
            m.addRow(new Object[]{x.id, x.fullName, x.phone, x.planName == null ? "-" : x.planName,
                Dates.format(x.endDate), days == null ? "-" : Math.max(days, 0), status});
        }
    }

    private void select(int id) {
        Member x = dao.find(id);
        if (x == null) {
            return;
        }
        currentId = x.id;
        v.txt_mem_id.setText(String.valueOf(x.id));
        v.txt_mem_name.setText(x.fullName);
        v.txt_mem_phone.setText(x.phone);
        v.txt_mem_email.setText(x.email);
        v.txt_mem_birth.setText(Dates.format(x.birthDate));
        v.txt_mem_emergency.setText(x.emergencyContact);
        v.txt_mem_notes.setText(x.notes);
        v.chk_mem_active.setSelected(x.active);
    }

    private void clear() {
        currentId = 0;
        v.txt_mem_id.setText("Nuevo");
        v.txt_mem_name.setText("");
        v.txt_mem_phone.setText("");
        v.txt_mem_email.setText("");
        v.txt_mem_birth.setText("");
        v.txt_mem_emergency.setText("");
        v.txt_mem_notes.setText("");
        v.chk_mem_active.setSelected(true);
        v.tbl_members.clearSelection();
        v.txt_mem_name.requestFocusInWindow();
    }

    private void save() {
        String name = Validator.text(v.txt_mem_name);
        String phone = Validator.text(v.txt_mem_phone);
        String email = Validator.text(v.txt_mem_email);
        String birthText = Validator.text(v.txt_mem_birth);
        if (name.isEmpty()) {
            Dialogs.warning("El nombre del socio es obligatorio.");
            return;
        }
        if (!phone.isEmpty() && !Validator.isPhone(phone)) {
            Dialogs.warning("El teléfono no es válido (7 a 20 dígitos).");
            return;
        }
        if (!email.isEmpty() && !Validator.isEmail(email)) {
            Dialogs.warning("El correo electrónico no es válido.");
            return;
        }
        LocalDate birth = null;
        if (!birthText.isEmpty()) {
            birth = Dates.parse(birthText);
            if (birth == null || birth.isAfter(LocalDate.now())) {
                Dialogs.warning("La fecha de nacimiento debe escribirse como dd/mm/aaaa.");
                return;
            }
        }
        Member x = new Member();
        x.id = currentId;
        x.fullName = name;
        x.phone = phone;
        x.email = email;
        x.birthDate = birth;
        x.emergencyContact = Validator.text(v.txt_mem_emergency);
        x.notes = Validator.text(v.txt_mem_notes);
        x.active = v.chk_mem_active.isSelected();
        boolean isNew = currentId == 0;
        int id = dao.save(x);
        if (id > 0) {
            load();
            select(id);
            if (isNew && Dialogs.confirm("Socio registrado con el número " + id + ".\n¿Desea cobrarle su membresía ahora?")) {
                MainController.chargeMembership(id);
            }
        }
    }

    private void delete() {
        if (currentId == 0) {
            Dialogs.warning("Seleccione un socio de la tabla.");
            return;
        }
        if (Dialogs.confirm("¿Eliminar al socio \"" + v.txt_mem_name.getText() + "\"?\n"
                + "Si tiene pagos registrados no podrá eliminarse; desmarque \"Activo\" en su lugar.") && dao.delete(currentId)) {
            clear();
            load();
        }
    }
}
