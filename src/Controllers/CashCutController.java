package Controllers;

import Models.MembershipsDao;
import Models.Payment;
import Models.Receipt;
import Models.SalesDao;
import Models.Session;
import Utils.Dates;
import Utils.Dialogs;
import Utils.Money;
import Utils.TableUtil;
import Utils.Theme;
import Views.CashCutPanel;
import Views.ReceiptDialog;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class CashCutController implements Refreshable {

    private final CashCutPanel v;
    private final SalesDao dao = new SalesDao();
    private final MembershipsDao memberships = new MembershipsDao();
    private LocalDate day;
    private BigDecimal cash, card, transfer, total, cancelled, msTotal, prodTotal;
    private int count;

    public CashCutController(CashCutPanel v) {
        this.v = v;
        TableUtil.styleWith(v.tbl_cut, (t, r) -> "Cancelada".equals(t.getValueAt(r, 7)) ? Theme.ROW_DANGER : null, 6);
        TableUtil.widths(v.tbl_cut, 55, 55, 210, 220, 150, 110, 100, 90);
        v.txt_cut_opening.setText("0.00");
        v.btn_cut_query.addActionListener(e -> query());
        v.txt_cut_date.addActionListener(e -> query());
        v.txt_cut_opening.addActionListener(e -> query());
        v.btn_cut_print.addActionListener(e -> print());
        if (!Session.isAdmin()) {
            v.txt_cut_date.setEditable(false);
        }
    }

    @Override
    public void refresh() {
        v.txt_cut_date.setText(Dates.today());
        query();
    }

    private BigDecimal opening() {
        try {
            String s = v.txt_cut_opening.getText().trim().replace(",", "").replace("$", "");
            BigDecimal b = s.isEmpty() ? BigDecimal.ZERO : new BigDecimal(s);
            return b.signum() < 0 ? BigDecimal.ZERO : b;
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private void query() {
        LocalDate d = Dates.parse(v.txt_cut_date.getText());
        if (d == null) {
            Dialogs.warning("Escriba la fecha como dd/mm/aaaa.");
            return;
        }
        day = d;
        cash = BigDecimal.ZERO;
        card = BigDecimal.ZERO;
        transfer = BigDecimal.ZERO;
        cancelled = BigDecimal.ZERO;
        msTotal = BigDecimal.ZERO;
        prodTotal = BigDecimal.ZERO;
        count = 0;
        DefaultTableModel m = TableUtil.clear(v.tbl_cut);
        List<Object[]> rows = new java.util.ArrayList<>(memberships.dayMovements(day));
        rows.addAll(dao.dayMovements(day));
        rows.sort((a, b) -> String.valueOf(a[1]).compareTo(String.valueOf(b[1])));
        for (Object[] r : rows) {
            BigDecimal amount = (BigDecimal) r[6];
            if ("Pagada".equals(r[7])) {
                count++;
                if (String.valueOf(r[2]).startsWith("Membres")) {
                    msTotal = msTotal.add(amount);
                } else {
                    prodTotal = prodTotal.add(amount);
                }
                if (Payment.CARD.equals(r[5])) {
                    card = card.add(amount);
                } else if (Payment.TRANSFER.equals(r[5])) {
                    transfer = transfer.add(amount);
                } else {
                    cash = cash.add(amount);
                }
            } else {
                cancelled = cancelled.add(amount);
            }
            m.addRow(new Object[]{r[0], r[1], r[2], r[3], r[4], r[5], Money.format(amount), r[7]});
        }
        total = cash.add(card).add(transfer);
        v.lbl_cut_count.setText(String.valueOf(count));
        v.lbl_cut_cash.setText("$" + Money.format(cash));
        v.lbl_cut_card.setText("$" + Money.format(card));
        v.lbl_cut_transfer.setText("$" + Money.format(transfer));
        v.lbl_cut_total.setText("$" + Money.format(total));
        v.lbl_cut_expected.setText("$" + Money.format(cash.add(opening())));
        v.lbl_cut_memberships.setText("$" + Money.format(msTotal));
        v.lbl_cut_products.setText("$" + Money.format(prodTotal));
    }

    private void print() {
        if (day == null) {
            query();
        }
        Receipt r = new Receipt();
        r.setTitle("CORTE DE CAJA");
        r.setDate(Dates.format(LocalDateTime.now()));
        r.setEmployeeLabel("Realizó:");
        r.setEmployee(Session.getFullName());
        r.addInfo("Día del corte:", Dates.format(day));
        r.addSummary("Movimientos cobrados:", String.valueOf(count));
        r.addSummary("Membresías:", "$" + Money.format(msTotal));
        r.addSummary("Productos:", "$" + Money.format(prodTotal));
        r.addSummary("Efectivo:", "$" + Money.format(cash));
        r.addSummary("Tarjeta:", "$" + Money.format(card));
        r.addSummary("Transferencia:", "$" + Money.format(transfer));
        r.addSummary("Cancelado:", "$" + Money.format(cancelled));
        r.addSummary("Fondo inicial:", "$" + Money.format(opening()));
        r.addSummary("Efectivo esperado en caja:", "$" + Money.format(cash.add(opening())));
        r.setTotalLabel("TOTAL COBRADO:");
        r.setTotal(total);
        r.setShowTax(false);
        r.setSignature(true);
        dao.saveCut(day, Session.getId(), opening(), cash, card, transfer, total);
        ReceiptDialog.show(SwingUtilities.getWindowAncestor(v), r);
    }
}
