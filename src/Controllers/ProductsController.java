package Controllers;

import Models.Product;
import Models.ProductsDao;
import Models.Session;
import Utils.Dialogs;
import Utils.Money;
import Utils.Settings;
import Utils.TableUtil;
import Utils.Theme;
import Utils.Validator;
import Views.ProductsPanel;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import javax.swing.table.DefaultTableModel;

public class ProductsController implements Refreshable {

    private final ProductsPanel v;
    private final ProductsDao dao = new ProductsDao();
    private int currentId = 0;

    public ProductsController(ProductsPanel v) {
        this.v = v;
        TableUtil.styleWith(v.tbl_products, (t, r) -> {
            if ("Inactivo".equals(t.getValueAt(r, 7))) {
                return Theme.STRIPE;
            }
            int stock = Integer.parseInt(t.getValueAt(r, 5).toString());
            int min = Integer.parseInt(t.getValueAt(r, 6).toString());
            return stock <= min ? Theme.ROW_DANGER : null;
        }, 3, 4, 5, 6);
        TableUtil.widths(v.tbl_products, 45, 140, 380, 90, 90, 90, 80, 80);
        v.btn_prod_add_stock.addActionListener(e -> addStock());
        v.btn_prod_save.addActionListener(e -> save());
        v.btn_prod_delete.addActionListener(e -> delete());
        v.btn_prod_clear.addActionListener(e -> clear());
        v.txt_prod_search.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                load();
            }
        });
        KeyAdapter margin = new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                margin();
            }
        };
        v.txt_prod_cost.addKeyListener(margin);
        v.txt_prod_price.addKeyListener(margin);
        v.tbl_products.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                select();
            }
        });
        if (!Session.isAdmin()) {
            v.btn_prod_save.setEnabled(false);
            v.btn_prod_delete.setEnabled(false);
            v.btn_prod_clear.setEnabled(false);
            v.btn_prod_add_stock.setEnabled(false);
        }
    }

    @Override
    public void refresh() {
        if (currentId == 0) {
            clear();
        }
        load();
    }

    private void load() {
        DefaultTableModel m = TableUtil.clear(v.tbl_products);
        for (Product p : dao.list(v.txt_prod_search.getText(), false)) {
            m.addRow(new Object[]{p.id, p.barcode, p.name, Money.format(p.costPrice),
                Money.format(p.salePrice), p.stock, p.minStock, p.active ? "Activo" : "Inactivo"});
        }
    }

    private void select() {
        Integer id = TableUtil.selectedId(v.tbl_products);
        Product p = id == null ? null : dao.find(id);
        if (p == null) {
            return;
        }
        currentId = p.id;
        v.txt_prod_id.setText(String.valueOf(p.id));
        v.txt_prod_barcode.setText(p.barcode);
        v.txt_prod_name.setText(p.name);
        v.txt_prod_cost.setText(Money.format(p.costPrice));
        v.txt_prod_price.setText(Money.format(p.salePrice));
        v.txt_prod_stock.setText(String.valueOf(p.stock));
        v.txt_prod_min.setText(String.valueOf(p.minStock));
        v.chk_prod_active.setSelected(p.active);
        margin();
    }

    private void clear() {
        currentId = 0;
        v.txt_prod_id.setText("Nuevo");
        v.txt_prod_barcode.setText("");
        v.txt_prod_name.setText("");
        v.txt_prod_cost.setText("");
        v.txt_prod_price.setText("");
        v.txt_prod_stock.setText("0");
        v.txt_prod_add.setText("");
        v.txt_prod_min.setText(String.valueOf(Settings.minStock()));
        v.chk_prod_active.setSelected(true);
        v.lbl_prod_margin.setText("-");
        v.tbl_products.clearSelection();
        v.txt_prod_barcode.requestFocusInWindow();
    }

    private void margin() {
        BigDecimal cost = parseMoney(v.txt_prod_cost.getText(), true);
        BigDecimal price = parseMoney(v.txt_prod_price.getText(), false);
        if (cost == null || price == null) {
            v.lbl_prod_margin.setText("-");
            return;
        }
        BigDecimal gain = price.subtract(cost);
        String pct = cost.signum() > 0
                ? " (" + gain.multiply(BigDecimal.valueOf(100)).divide(cost, 0, RoundingMode.HALF_UP) + "%)" : "";
        v.lbl_prod_margin.setText("$" + Money.format(gain) + pct);
        v.lbl_prod_margin.setForeground(gain.signum() < 0 ? Theme.DANGER : Theme.SUCCESS);
    }

    private static BigDecimal parseMoney(String s, boolean allowZero) {
        if (s == null || s.trim().isEmpty()) {
            return allowZero ? BigDecimal.ZERO : null;
        }
        try {
            BigDecimal v = new BigDecimal(s.trim().replace(",", "").replace("$", ""));
            return v.signum() < 0 || (!allowZero && v.signum() == 0) || v.scale() > 2 ? null : v;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void save() {
        String barcode = Validator.text(v.txt_prod_barcode);
        String name = Validator.text(v.txt_prod_name);
        if (barcode.isEmpty() || name.isEmpty()) {
            Dialogs.warning("El código de barras y el nombre son obligatorios.");
            return;
        }
        BigDecimal cost = parseMoney(v.txt_prod_cost.getText(), true);
        BigDecimal price = parseMoney(v.txt_prod_price.getText(), false);
        if (cost == null || price == null) {
            Dialogs.warning("Revise los precios: deben ser números positivos con máximo 2 decimales.");
            return;
        }
        if (price.compareTo(cost) < 0 && !Dialogs.confirm("El precio de venta es menor que el de compra. ¿Guardar de todos modos?")) {
            return;
        }
        Integer min = Validator.positiveInt(v.txt_prod_min.getText());
        if (min == null && !"0".equals(v.txt_prod_min.getText().trim())) {
            Dialogs.warning("El stock mínimo debe ser un número entero.");
            return;
        }
        int stock = 0;
        Product p = new Product();
        p.id = currentId;
        p.barcode = barcode;
        p.name = name;
        p.costPrice = cost;
        p.salePrice = price;
        p.stock = stock;
        p.minStock = min == null ? 0 : min;
        p.active = v.chk_prod_active.isSelected();
        if (dao.save(p)) {
            Dialogs.info("Producto guardado.");
            clear();
            load();
        }
    }

    private void addStock() {
        if (currentId == 0) {
            Dialogs.warning("Seleccione un producto de la tabla (o guárdelo primero).");
            return;
        }
        Integer qty = Validator.positiveInt(v.txt_prod_add.getText());
        if (qty == null) {
            Dialogs.warning("Escriba cuántas piezas llegaron (número entero mayor que 0).");
            v.txt_prod_add.requestFocusInWindow();
            return;
        }
        BigDecimal cost = parseMoney(v.txt_prod_cost.getText(), true);
        if (cost == null) {
            Dialogs.warning("Revise el precio de compra.");
            return;
        }
        int id = currentId;
        if (dao.addStock(id, qty, cost)) {
            load();
            Product p = dao.find(id);
            v.txt_prod_stock.setText(p == null ? "" : String.valueOf(p.stock));
            v.txt_prod_add.setText("");
            Dialogs.info("Se agregaron " + qty + " pieza(s).");
        }
    }

    private void delete() {
        if (currentId == 0) {
            Dialogs.warning("Seleccione un producto de la tabla.");
            return;
        }
        if (Dialogs.confirm("¿Eliminar \"" + v.txt_prod_name.getText() + "\"?\n"
                + "Si ya tiene ventas no podrá eliminarse; desmarque \"Activo\" en su lugar.") && dao.delete(currentId)) {
            clear();
            load();
        }
    }
}
