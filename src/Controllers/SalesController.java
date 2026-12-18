package Controllers;

import Models.BusinessException;
import Models.LineItem;
import Models.Payment;
import Models.Product;
import Models.ProductsDao;
import Models.SalesDao;
import Models.Session;
import Utils.Dialogs;
import Utils.Money;
import Utils.TableUtil;
import Utils.Validator;
import Views.PaymentDialog;
import Views.ReceiptDialog;
import Views.SalesPanel;
import Views.SearchDialog;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Venta de productos en recepcion. */
public class SalesController implements Refreshable {

    private static final int C_ID = 0, C_CODE = 1, C_NAME = 2, C_QTY = 3, C_PRICE = 4, C_AMOUNT = 5;

    private final SalesPanel v;
    private final ProductsDao products = new ProductsDao();
    private final SalesDao sales = new SalesDao();
    /** Existencia conocida de cada producto agregado (id -> stock). */
    private final java.util.Map<Integer, Integer> stock = new java.util.HashMap<>();

    public SalesController(SalesPanel v) {
        this.v = v;
        TableUtil.style(v.tbl_cart, C_QTY, C_PRICE, C_AMOUNT);
        TableUtil.widths(v.tbl_cart, 0, 140, 340, 90, 100, 110);
        v.tbl_cart.getColumnModel().removeColumn(v.tbl_cart.getColumnModel().getColumn(C_ID));
        v.tbl_cart.setRowHeight(32);
        v.txt_sale_qty.setText("1");

        v.txt_sale_code.addActionListener(e -> addFromField());
        v.txt_sale_qty.addActionListener(e -> addFromField());
        v.btn_sale_add.addActionListener(e -> addFromField());
        v.btn_sale_search.addActionListener(e -> search());
        v.btn_sale_plus.addActionListener(e -> changeQty(1));
        v.btn_sale_minus.addActionListener(e -> changeQty(-1));
        v.btn_sale_remove.addActionListener(e -> removeSelected());
        v.btn_sale_cancel.addActionListener(e -> cancelSale());
        v.btn_sale_charge.addActionListener(e -> charge());

        key(KeyEvent.VK_F2, this::search);
        key(KeyEvent.VK_F12, this::charge);
        key(KeyEvent.VK_ESCAPE, this::cancelSale);
        v.tbl_cart.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "remove");
        v.tbl_cart.getActionMap().put("remove", action(this::removeSelected));
        v.tbl_cart.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ADD, 0), "plus");
        v.tbl_cart.getActionMap().put("plus", action(() -> changeQty(1)));
        v.tbl_cart.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, 0), "minus");
        v.tbl_cart.getActionMap().put("minus", action(() -> changeQty(-1)));
    }

    private static AbstractAction action(Runnable r) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                r.run();
            }
        };
    }

    private void key(int code, Runnable r) {
        v.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(code, 0), "k" + code);
        v.getActionMap().put("k" + code, action(r));
    }

    @Override
    public void refresh() {
        SwingUtilities.invokeLater(() -> v.txt_sale_code.requestFocusInWindow());
    }

    private void addFromField() {
        String code = v.txt_sale_code.getText().trim();
        if (code.isEmpty()) {
            return;
        }
        Integer qty = Validator.positiveInt(v.txt_sale_qty.getText());
        if (qty == null) {
            Dialogs.warning("La cantidad debe ser un número entero mayor que 0.");
            v.txt_sale_qty.setText("1");
            return;
        }
        Product p = products.findByBarcode(code);
        if (p == null) {
            // no es un codigo: buscar por nombre
            search();
            return;
        }
        add(p, qty);
    }

    private void search() {
        Object[] row = SearchDialog.show(SwingUtilities.getWindowAncestor(v), "Buscar producto",
                new String[]{"Id", "Código", "Producto", "Precio", "Existencia"}, products::searchRows,
                v.txt_sale_code.getText().trim());
        if (row != null) {
            Product p = products.find(Integer.parseInt(row[0].toString()));
            Integer qty = Validator.positiveInt(v.txt_sale_qty.getText());
            if (p != null) {
                add(p, qty == null ? 1 : qty);
            }
        }
        v.txt_sale_code.requestFocusInWindow();
    }

    private void add(Product p, int qty) {
        if (!p.active) {
            Dialogs.warning("El producto \"" + p.name + "\" está desactivado.");
            return;
        }
        stock.put(p.id, p.stock);
        DefaultTableModel m = (DefaultTableModel) v.tbl_cart.getModel();
        for (int r = 0; r < m.getRowCount(); r++) {
            if (Integer.parseInt(m.getValueAt(r, C_ID).toString()) == p.id) {
                int newQty = Integer.parseInt(m.getValueAt(r, C_QTY).toString()) + qty;
                setQty(r, newQty);
                select(r);
                resetInput();
                return;
            }
        }
        if (qty > p.stock) {
            Dialogs.warning("Solo hay " + p.stock + " pieza(s) de \"" + p.name + "\".");
            return;
        }
        m.addRow(new Object[]{p.id, p.barcode, p.name, qty, Money.format(p.salePrice),
            Money.format(Money.subtotal(p.salePrice, qty))});
        select(m.getRowCount() - 1);
        resetInput();
        totals();
    }

    private void select(int row) {
        v.tbl_cart.setRowSelectionInterval(row, row);
        v.tbl_cart.scrollRectToVisible(v.tbl_cart.getCellRect(row, 0, true));
    }

    private void resetInput() {
        v.txt_sale_code.setText("");
        v.txt_sale_qty.setText("1");
        v.txt_sale_code.requestFocusInWindow();
    }

    private void setQty(int row, int qty) {
        DefaultTableModel m = (DefaultTableModel) v.tbl_cart.getModel();
        int id = Integer.parseInt(m.getValueAt(row, C_ID).toString());
        int available = stock.getOrDefault(id, Integer.MAX_VALUE);
        if (qty > available) {
            Dialogs.warning("Solo hay " + available + " pieza(s) de \"" + m.getValueAt(row, C_NAME) + "\".");
            return;
        }
        if (qty <= 0) {
            m.removeRow(row);
        } else {
            BigDecimal price = Money.of(m.getValueAt(row, C_PRICE));
            m.setValueAt(qty, row, C_QTY);
            m.setValueAt(Money.format(Money.subtotal(price, qty)), row, C_AMOUNT);
        }
        totals();
    }

    private void changeQty(int delta) {
        int row = v.tbl_cart.getSelectedRow();
        if (row < 0) {
            Dialogs.warning("Seleccione un producto de la lista.");
            return;
        }
        int qty = Integer.parseInt(v.tbl_cart.getModel().getValueAt(row, C_QTY).toString()) + delta;
        setQty(row, qty);
        if (row < v.tbl_cart.getRowCount()) {
            select(row);
        }
    }

    private void removeSelected() {
        int row = v.tbl_cart.getSelectedRow();
        if (row < 0) {
            Dialogs.warning("Seleccione el producto que desea quitar.");
            return;
        }
        ((DefaultTableModel) v.tbl_cart.getModel()).removeRow(row);
        totals();
        v.txt_sale_code.requestFocusInWindow();
    }

    private void cancelSale() {
        if (v.tbl_cart.getRowCount() == 0) {
            return;
        }
        if (Dialogs.confirm("¿Cancelar la venta en curso?")) {
            clear();
        }
    }

    private void clear() {
        TableUtil.clear(v.tbl_cart);
        stock.clear();
        totals();
        resetInput();
    }

    private BigDecimal totals() {
        BigDecimal total = BigDecimal.ZERO;
        int items = 0;
        DefaultTableModel m = (DefaultTableModel) v.tbl_cart.getModel();
        for (int r = 0; r < m.getRowCount(); r++) {
            total = total.add(Money.of(m.getValueAt(r, C_AMOUNT)));
            items += Integer.parseInt(m.getValueAt(r, C_QTY).toString());
        }
        v.lbl_sale_total.setText("$" + Money.format(total));
        v.lbl_sale_items.setText(String.valueOf(items));
        return total;
    }

    private void charge() {
        DefaultTableModel m = (DefaultTableModel) v.tbl_cart.getModel();
        if (m.getRowCount() == 0) {
            Dialogs.warning("Agregue al menos un producto.");
            return;
        }
        List<LineItem> items = new ArrayList<>();
        for (int r = 0; r < m.getRowCount(); r++) {
            items.add(new LineItem(Integer.parseInt(m.getValueAt(r, C_ID).toString()), String.valueOf(m.getValueAt(r, C_NAME)),
                    Integer.parseInt(m.getValueAt(r, C_QTY).toString()), Money.of(m.getValueAt(r, C_PRICE))));
        }
        BigDecimal total = totals();
        Payment pay = PaymentDialog.ask(SwingUtilities.getWindowAncestor(v), "Venta de mostrador", total);
        if (pay == null) {
            return;
        }
        try {
            int folio = sales.register(Session.getId(), items, pay);
            clear();
            ReceiptDialog.show(SwingUtilities.getWindowAncestor(v), sales.receipt(folio));
            v.txt_sale_code.requestFocusInWindow();
        } catch (BusinessException e) {
            Dialogs.warning(e.getMessage());
        } catch (SQLException e) {
            Dialogs.dbError("registrar la venta", e);
        }
    }
}
