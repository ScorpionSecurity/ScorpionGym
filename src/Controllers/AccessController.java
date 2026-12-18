package Controllers;

import Models.AttendanceDao;
import Models.Member;
import Models.MembersDao;
import Models.Session;
import Utils.Dates;
import Utils.Dialogs;
import Utils.Settings;
import Utils.TableUtil;
import Utils.Theme;
import Views.AccessPanel;
import Views.SearchDialog;
import java.awt.Color;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Recepcion: valida la membresia y registra la entrada del socio. */
public class AccessController implements Refreshable {

    private final AccessPanel v;
    private final MembersDao members = new MembersDao();
    private final AttendanceDao attendance = new AttendanceDao();
    private Member shown;

    public AccessController(AccessPanel v) {
        this.v = v;
        TableUtil.style(v.tbl_access);
        TableUtil.widths(v.tbl_access, 55, 150, 80, 75);
        Theme.button(v.btn_acc_check, Theme.ACCENT);
        v.txt_acc_member.addActionListener(e -> check());
        v.btn_acc_check.addActionListener(e -> check());
        v.btn_acc_renew.addActionListener(e -> {
            if (shown != null) {
                MainController.chargeMembership(shown.id);
            }
        });
        v.btn_acc_renew.setVisible(false);
    }

    @Override
    public void refresh() {
        loadToday();
        SwingUtilities.invokeLater(() -> v.txt_acc_member.requestFocusInWindow());
    }

    private void loadToday() {
        DefaultTableModel m = TableUtil.clear(v.tbl_access);
        List<Object[]> rows = attendance.day(LocalDate.now());
        for (Object[] r : rows) {
            m.addRow(r);
        }
        v.lbl_acc_count.setText(String.valueOf(rows.size()));
    }

    private void check() {
        String text = v.txt_acc_member.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        Member m = members.findExact(text);
        if (m == null) {
            Object[] row = SearchDialog.show(SwingUtilities.getWindowAncestor(v), "Buscar socio",
                    new String[]{"Núm.", "Socio", "Teléfono", "Vence"}, members::searchRows, text);
            if (row == null) {
                v.txt_acc_member.selectAll();
                return;
            }
            m = members.find(Integer.parseInt(row[0].toString()));
        }
        if (m == null) {
            return;
        }
        show(m);
        v.txt_acc_member.setText("");
        v.txt_acc_member.requestFocusInWindow();
    }

    private void show(Member m) {
        shown = m;
        int warn = Settings.getInt(Settings.EXPIRY_DAYS, 5);
        String status = m.status(warn);
        Long days = m.daysLeft();
        v.lbl_acc_name.setText(m.fullName);
        v.lbl_acc_id.setText(String.valueOf(m.id));
        v.lbl_acc_plan.setText(m.planName == null ? "Sin membresía" : m.planName);
        v.lbl_acc_period.setText(m.endDate == null ? "-" : Dates.format(m.startDate) + " al " + Dates.format(m.endDate));
        v.lbl_acc_days.setText(days == null ? "-" : String.valueOf(Math.max(days, 0)));
        v.lbl_acc_last.setText(m.lastVisit == null ? "Primera visita" : Dates.format(m.lastVisit));
        v.btn_acc_renew.setVisible(true);

        boolean allowed = m.active && (Member.VIGENTE.equals(status) || Member.POR_VENCER.equals(status))
                && !m.startDate.isAfter(LocalDate.now());
        Color bg;
        String head;
        String note;
        if (!m.active) {
            bg = Theme.DANGER;
            head = "SOCIO INACTIVO";
            note = "El socio está dado de baja. Actívelo en Socios.";
        } else if (allowed) {
            boolean warning = Member.POR_VENCER.equals(status);
            bg = warning ? Theme.WARNING : Theme.SUCCESS;
            head = warning ? "ACCESO PERMITIDO · POR VENCER" : "ACCESO PERMITIDO";
            note = warning ? "Recuérdele renovar: su membresía vence pronto." : "Membresía vigente. ¡Buen entrenamiento!";
            if (attendance.register(m.id, Session.getId())) {
                loadToday();
            }
        } else if (m.startDate != null && m.startDate.isAfter(LocalDate.now()) && days != null && days >= 0) {
            bg = Theme.WARNING;
            head = "MEMBRESÍA AÚN NO INICIA";
            note = "Su membresía comienza el " + Dates.format(m.startDate) + ".";
        } else {
            bg = Theme.DANGER;
            head = Member.SIN.equals(status) ? "SIN MEMBRESÍA" : "MEMBRESÍA VENCIDA";
            note = days == null ? "El socio no tiene pagos registrados." :
                    "Venció hace " + ChronoUnit.DAYS.between(m.endDate, LocalDate.now()) + " día(s). Cobre la renovación.";
        }
        v.lbl_acc_status.setBackground(bg);
        v.lbl_acc_status.setForeground(Color.WHITE);
        v.lbl_acc_status.setText(head);
        v.lbl_acc_days.setForeground(allowed ? Theme.TEXT : Theme.DANGER);
        v.lbl_acc_note.setText(note);
        if (!allowed) {
            java.awt.Toolkit.getDefaultToolkit().beep();
        }
    }
}
