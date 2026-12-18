package Controllers;

import Models.Member;
import Models.MembersDao;
import Models.MembershipsDao;
import Models.Payment;
import Models.PlansDao;
import Models.Session;
import Utils.Dates;
import Utils.Dialogs;
import Utils.Money;
import Utils.TableUtil;
import Utils.Theme;
import Utils.Validator;
import Views.MembershipsPanel;
import Views.PaymentDialog;
import Views.ReceiptDialog;
import Views.SearchDialog;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Inscripcion y renovacion de membresias. */
public class MembershipsController implements Refreshable {

    private final MembershipsPanel v;
    private final MembersDao members = new MembersDao();
    private final PlansDao plans = new PlansDao();
    private final MembershipsDao dao = new MembershipsDao();
    private final List<Object[]> planRows = new ArrayList<>();
    private Member member;

    public MembershipsController(MembershipsPanel v) {
        this.v = v;
        TableUtil.style(v.tbl_ms_plans, 1, 2);
        TableUtil.widths(v.tbl_ms_plans, 180, 50, 90);
        TableUtil.styleWith(v.tbl_ms_history, (t, r) -> "Cancelada".equals(t.getValueAt(r, 7)) ? Theme.ROW_DANGER : null, 5);
        TableUtil.widths(v.tbl_ms_history, 55, 130, 170, 95, 95, 90, 100, 85);
        v.txt_ms_member.addActionListener(e -> findMember());
        v.btn_ms_search.addActionListener(e -> search(v.txt_ms_member.getText()));
        v.cmb_ms_plan.addActionListener(e -> planChanged());
        v.txt_ms_start.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                updateEnd();
            }
        });
        v.btn_ms_charge.addActionListener(e -> charge());
        v.tbl_ms_history.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Integer id = TableUtil.selectedId(v.tbl_ms_history);
                if (e.getClickCount() == 2 && id != null) {
                    ReceiptDialog.show(SwingUtilities.getWindowAncestor(v), dao.receipt(id));
                }
            }
        });
        v.tbl_ms_history.setToolTipText("Doble clic para reimprimir el recibo");
        v.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "search");
        v.getActionMap().put("search", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                search(v.txt_ms_member.getText());
            }
        });
    }

    @Override
    public void refresh() {
        planRows.clear();
        planRows.addAll(plans.list(true));
        DefaultTableModel pm = TableUtil.clear(v.tbl_ms_plans);
        v.cmb_ms_plan.removeAllItems();
        for (Object[] p : planRows) {
            pm.addRow(new Object[]{p[1], p[2], Money.format((BigDecimal) p[3])});
            v.cmb_ms_plan.addItem(new Models.ComboItem(((Number) p[0]).intValue(),
                    p[1] + "  ·  " + p[2] + " días  ·  $" + Money.format((BigDecimal) p[3])));
        }
        if (member != null) {
            load(member.id);
        } else {
            clearMember();
        }
        SwingUtilities.invokeLater(() -> v.txt_ms_member.requestFocusInWindow());
    }

    private void clearMember() {
        member = null;
        v.lbl_ms_name.setText("Escriba el número, teléfono o nombre del socio");
        v.lbl_ms_current.setText("");
        v.txt_ms_start.setText(Dates.today());
        TableUtil.clear(v.tbl_ms_history);
        planChanged();
    }

    /** Carga el socio indicado (tambien desde Socios y Recepcion). */
    public void load(int memberId) {
        Member m = members.find(memberId);
        if (m == null) {
            return;
        }
        member = m;
        v.txt_ms_member.setText(String.valueOf(m.id));
        v.lbl_ms_name.setText(m.fullName + "  (No. " + m.id + ")");
        LocalDate start = LocalDate.now();
        if (m.endDate != null && !m.endDate.isBefore(LocalDate.now())) {
            start = m.endDate.plusDays(1);
            v.lbl_ms_current.setText("Membresía actual: " + m.planName + ", vence el " + Dates.format(m.endDate)
                    + ". La renovación empieza al día siguiente.");
            v.lbl_ms_current.setForeground(Theme.SUCCESS);
        } else if (m.endDate != null) {
            v.lbl_ms_current.setText("Su última membresía (" + m.planName + ") venció el " + Dates.format(m.endDate) + ".");
            v.lbl_ms_current.setForeground(Theme.DANGER);
        } else {
            v.lbl_ms_current.setText("Socio nuevo: sin membresías anteriores.");
            v.lbl_ms_current.setForeground(Theme.MUTED);
        }
        v.txt_ms_start.setText(Dates.format(start));
        DefaultTableModel h = TableUtil.clear(v.tbl_ms_history);
        for (Object[] r : dao.history(m.id)) {
            h.addRow(r);
        }
        planChanged();
    }

    private void findMember() {
        String text = v.txt_ms_member.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        Member m = members.findExact(text);
        if (m != null) {
            load(m.id);
        } else {
            search(text);
        }
    }

    private void search(String text) {
        Object[] row = SearchDialog.show(SwingUtilities.getWindowAncestor(v), "Buscar socio",
                new String[]{"Núm.", "Socio", "Teléfono", "Vence"}, members::searchRows, text);
        if (row != null) {
            load(Integer.parseInt(row[0].toString()));
        }
    }

    private Object[] selectedPlan() {
        int i = v.cmb_ms_plan.getSelectedIndex();
        return i < 0 || i >= planRows.size() ? null : planRows.get(i);
    }

    private void planChanged() {
        Object[] p = selectedPlan();
        v.txt_ms_price.setText(p == null ? "" : Money.format((BigDecimal) p[3]));
        updateEnd();
    }

    private LocalDate endDate() {
        Object[] p = selectedPlan();
        LocalDate start = Dates.parse(v.txt_ms_start.getText());
        if (p == null || start == null) {
            return null;
        }
        return start.plusDays(((Number) p[2]).intValue() - 1L);
    }

    private void updateEnd() {
        LocalDate end = endDate();
        v.lbl_ms_end.setText(end == null ? "-" : Dates.format(end));
        v.lbl_ms_hint.setText(end == null ? "Escriba la fecha de inicio como dd/mm/aaaa."
                : "El socio podrá entrar del " + v.txt_ms_start.getText().trim() + " al " + Dates.format(end) + " (inclusive).");
    }

    private void charge() {
        if (member == null) {
            Dialogs.warning("Primero elija al socio.");
            v.txt_ms_member.requestFocusInWindow();
            return;
        }
        if (!member.active) {
            Dialogs.warning("El socio está inactivo. Actívelo en Socios antes de cobrar.");
            return;
        }
        Object[] p = selectedPlan();
        if (p == null) {
            Dialogs.warning("No hay planes activos. Registre uno en Planes.");
            return;
        }
        LocalDate start = Dates.parse(v.txt_ms_start.getText());
        if (start == null) {
            Dialogs.warning("La fecha de inicio debe escribirse como dd/mm/aaaa.");
            return;
        }
        BigDecimal price = Validator.positiveMoney(v.txt_ms_price.getText());
        if (price == null) {
            Dialogs.warning("El precio debe ser mayor que 0 con máximo 2 decimales.");
            return;
        }
        LocalDate end = endDate();
        Payment pay = PaymentDialog.ask(SwingUtilities.getWindowAncestor(v),
                "Socio: " + member.fullName + "  ·  " + p[1], price);
        if (pay == null) {
            return;
        }
        try {
            int folio = dao.charge(member.id, ((Number) p[0]).intValue(), start, end, price, pay, Session.getId());
            int id = member.id;
            ReceiptDialog.show(SwingUtilities.getWindowAncestor(v), dao.receipt(folio));
            load(id);
        } catch (SQLException e) {
            Dialogs.dbError("registrar el pago", e);
        }
    }
}
