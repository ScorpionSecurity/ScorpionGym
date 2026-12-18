package Controllers;

import Models.AttendanceDao;
import Models.Member;
import Models.MembersDao;
import Models.MembershipsDao;
import Models.SalesDao;
import Models.Session;
import Utils.CsvExport;
import Utils.Dates;
import Utils.Dialogs;
import Utils.Money;
import Utils.Settings;
import Utils.TableUtil;
import Utils.Theme;
import Views.ReceiptDialog;
import Views.ReportsPanel;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class ReportsController implements Refreshable {

    private static final int PAYMENTS = 0, EXPIRING = 1, EXPIRED = 2, ATTENDANCE = 3, SALES = 4, LOW = 5;

    private final ReportsPanel v;
    private final MembershipsDao memberships = new MembershipsDao();
    private final MembersDao members = new MembersDao();
    private final AttendanceDao attendance = new AttendanceDao();
    private final SalesDao sales = new SalesDao();
    private int shown = -1;

    public ReportsController(ReportsPanel v) {
        this.v = v;
        v.btn_rep_query.addActionListener(e -> query());
        v.cmb_rep_type.addActionListener(e -> query());
        v.btn_rep_export.addActionListener(e -> CsvExport.export(v, v.tbl_report,
                String.valueOf(v.cmb_rep_type.getSelectedItem()) + " " + v.txt_rep_from.getText().replace('/', '-')));
        v.btn_rep_reprint.addActionListener(e -> reprint());
        v.btn_rep_cancel.addActionListener(e -> cancel());
        v.tbl_report.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    if (shown == EXPIRING || shown == EXPIRED) {
                        Integer id = TableUtil.selectedId(v.tbl_report);
                        if (id != null) {
                            MainController.chargeMembership(id);
                        }
                    } else {
                        reprint();
                    }
                }
            }
        });
    }

    @Override
    public void refresh() {
        if (v.txt_rep_from.getText().trim().isEmpty()) {
            v.txt_rep_from.setText(Dates.format(LocalDate.now().withDayOfMonth(1)));
            v.txt_rep_to.setText(Dates.today());
        }
        query();
    }

    private DefaultTableModel columns(String... cols) {
        DefaultTableModel m = new DefaultTableModel(cols, 0);
        v.tbl_report.setModel(m);
        return m;
    }

    private void query() {
        LocalDate from = Dates.parse(v.txt_rep_from.getText());
        LocalDate to = Dates.parse(v.txt_rep_to.getText());
        if (from == null || to == null || to.isBefore(from)) {
            Dialogs.warning("Revise las fechas (dd/mm/aaaa). La fecha final no puede ser anterior a la inicial.");
            return;
        }
        int type = v.cmb_rep_type.getSelectedIndex();
        shown = type;
        BigDecimal sum = BigDecimal.ZERO;
        int rows = 0;
        int warn = Settings.getInt(Settings.EXPIRY_DAYS, 5);
        switch (type) {
            case PAYMENTS: {
                DefaultTableModel m = columns("Folio", "Fecha", "Socio", "Plan", "Vigencia", "Recibió", "Pago", "Importe", "Estado");
                for (Object[] r : memberships.paymentsBetween(from, to)) {
                    if ("Pagada".equals(r[8])) {
                        sum = sum.add((BigDecimal) r[7]);
                    }
                    r[7] = Money.format((BigDecimal) r[7]);
                    m.addRow(r);
                    rows++;
                }
                TableUtil.styleWith(v.tbl_report, (t, r) -> "Cancelada".equals(t.getValueAt(r, 8)) ? Theme.ROW_DANGER : null, 7);
                TableUtil.widths(v.tbl_report, 50, 120, 190, 120, 170, 120, 90, 80, 80);
                v.lbl_rep_summary.setText(rows + " pagos  ·  Total cobrado: $" + Money.format(sum));
                break;
            }
            case EXPIRING:
            case EXPIRED: {
                DefaultTableModel m = columns("Núm.", "Socio", "Teléfono", "Plan", "Vence", "Días");
                for (Member x : members.list("")) {
                    if (!x.active) {
                        continue;
                    }
                    String st = x.status(warn);
                    boolean match = type == EXPIRING ? Member.POR_VENCER.equals(st)
                            : Member.VENCIDA.equals(st) || Member.SIN.equals(st);
                    if (match) {
                        Long d = x.daysLeft();
                        m.addRow(new Object[]{x.id, x.fullName, x.phone, x.planName == null ? "-" : x.planName,
                            Dates.format(x.endDate), d == null ? "-" : d});
                        rows++;
                    }
                }
                TableUtil.styleWith(v.tbl_report, (t, r) -> type == EXPIRING ? Theme.ROW_WARNING : Theme.ROW_DANGER, 0, 5);
                TableUtil.widths(v.tbl_report, 60, 330, 150, 180, 120, 80);
                v.lbl_rep_summary.setText(rows + (type == EXPIRING
                        ? " socios vencen en los próximos " + warn + " días" : " socios con membresía vencida o sin pagar")
                        + "  ·  Doble clic para cobrar");
                break;
            }
            case ATTENDANCE: {
                DefaultTableModel m = columns("Fecha y hora", "Núm.", "Socio", "Teléfono", "Registró");
                for (Object[] r : attendance.between(from, to)) {
                    m.addRow(r);
                    rows++;
                }
                TableUtil.style(v.tbl_report, 1);
                TableUtil.widths(v.tbl_report, 150, 70, 350, 150, 200);
                v.lbl_rep_summary.setText(rows + " entradas en el periodo");
                break;
            }
            case SALES: {
                DefaultTableModel m = columns("Folio", "Fecha", "Concepto", "Cajero", "Forma de pago", "Total", "Estado");
                for (Object[] r : sales.salesBetween(from, to)) {
                    if ("Pagada".equals(r[6])) {
                        sum = sum.add((BigDecimal) r[5]);
                    }
                    r[5] = Money.format((BigDecimal) r[5]);
                    m.addRow(r);
                    rows++;
                }
                TableUtil.styleWith(v.tbl_report, (t, r) -> "Cancelada".equals(t.getValueAt(r, 6)) ? Theme.ROW_DANGER : null, 5);
                v.lbl_rep_summary.setText(rows + " ventas  ·  Total: $" + Money.format(sum));
                break;
            }
            default: {
                DefaultTableModel m = columns("Código", "Producto", "", "Existencia", "Mínimo");
                for (Object[] r : sales.lowStock()) {
                    m.addRow(r);
                    rows++;
                }
                v.tbl_report.getColumnModel().removeColumn(v.tbl_report.getColumnModel().getColumn(2));
                TableUtil.styleWith(v.tbl_report, (t, r) -> Theme.ROW_DANGER, 2, 3);
                v.lbl_rep_summary.setText(rows + " productos por surtir (no depende de las fechas)");
            }
        }
        v.btn_rep_reprint.setEnabled(type == PAYMENTS || type == SALES);
        v.btn_rep_cancel.setEnabled((type == PAYMENTS || type == SALES) && Session.isAdmin());
    }

    private void reprint() {
        Integer id = TableUtil.selectedId(v.tbl_report);
        if (shown != PAYMENTS && shown != SALES) {
            return;
        }
        if (id == null) {
            Dialogs.warning("Seleccione un renglón de la tabla.");
            return;
        }
        ReceiptDialog.show(SwingUtilities.getWindowAncestor(v),
                shown == PAYMENTS ? memberships.receipt(id) : sales.receipt(id));
    }

    private void cancel() {
        Integer id = TableUtil.selectedId(v.tbl_report);
        if ((shown != PAYMENTS && shown != SALES) || id == null) {
            Dialogs.warning("Seleccione un pago o una venta del reporte.");
            return;
        }
        String what = shown == PAYMENTS ? "el pago de membresía" : "la venta";
        if (!Dialogs.confirm("¿Cancelar " + what + " con folio " + id + "?")) {
            return;
        }
        boolean ok = shown == PAYMENTS ? memberships.cancel(id) : sales.cancel(id, Session.getId());
        if (ok) {
            Dialogs.info("Movimiento cancelado.");
            query();
        }
    }
}
