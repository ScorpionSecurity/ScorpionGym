package Models;

import Utils.Dialogs;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ProductsDao {

    private static final String SELECT = "SELECT p.id, p.barcode, p.name, NULL, NULL, p.cost_price, "
            + "p.sale_price, p.stock, p.min_stock, p.active FROM products p ";

    private static Product map(Object[] r) {
        Product p = new Product();
        p.id = ((Number) r[0]).intValue();
        p.barcode = String.valueOf(r[1]);
        p.name = String.valueOf(r[2]);
        p.categoryId = r[3] == null ? 0 : ((Number) r[3]).intValue();
        p.categoryName = r[4] == null ? "" : String.valueOf(r[4]);
        p.costPrice = (BigDecimal) r[5];
        p.salePrice = (BigDecimal) r[6];
        p.stock = ((Number) r[7]).intValue();
        p.minStock = ((Number) r[8]).intValue();
        p.active = r[9] instanceof Boolean ? (Boolean) r[9] : ((Number) r[9]).intValue() == 1;
        return p;
    }

    public List<Product> list(String filter, boolean onlyActive) {
        List<Product> list = new ArrayList<>();
        String f = "%" + (filter == null ? "" : filter.trim()) + "%";
        try {
            for (Object[] r : Db.query(SELECT + "WHERE (p.name LIKE ? OR p.barcode LIKE ?)"
                    + (onlyActive ? " AND p.active = 1" : "") + " ORDER BY p.name LIMIT 1000", f, f)) {
                list.add(map(r));
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar los productos", e);
        }
        return list;
    }

    public Product find(int id) {
        try {
            Object[] r = Db.one(SELECT + "WHERE p.id = ?", id);
            return r == null ? null : map(r);
        } catch (SQLException e) {
            Dialogs.dbError("buscar el producto", e);
            return null;
        }
    }

    public Product findByBarcode(String barcode) {
        try {
            Object[] r = Db.one(SELECT + "WHERE p.barcode = ?", barcode.trim());
            return r == null ? null : map(r);
        } catch (SQLException e) {
            Dialogs.dbError("buscar el producto", e);
            return null;
        }
    }

    /** Filas para la ventana de busqueda: Id, Codigo, Producto, Precio, Existencia. */
    public List<Object[]> searchRows(String text) {
        List<Object[]> rows = new ArrayList<>();
        for (Product p : list(text, true)) {
            rows.add(new Object[]{p.id, p.barcode, p.name, Utils.Money.format(p.salePrice), p.stock});
        }
        return rows;
    }

    public boolean save(Product p) {
        try {
            if (p.id == 0) {
                Db.update("INSERT INTO products (barcode, name, cost_price, sale_price, stock, min_stock, active) "
                        + "VALUES (?,?,?,?,?,?,?)", p.barcode, p.name, p.costPrice, p.salePrice, p.stock,
                        p.minStock, p.active);
            } else {
                Db.update("UPDATE products SET barcode=?, name=?, cost_price=?, sale_price=?, "
                        + "min_stock=?, active=? WHERE id=?", p.barcode, p.name, p.costPrice, p.salePrice,
                        p.minStock, p.active, p.id);
            }
            return true;
        } catch (SQLException e) {
            Dialogs.dbError("guardar el producto", e);
            return false;
        }
    }

    /** Suma piezas a la existencia (entrada de mercancia). */
    public boolean addStock(int id, int qty, java.math.BigDecimal cost) {
        try {
            return Db.update("UPDATE products SET stock = stock + ?, cost_price = ? WHERE id = ?", qty, cost, id) > 0;
        } catch (SQLException e) {
            Dialogs.dbError("dar entrada al producto", e);
            return false;
        }
    }

    public boolean delete(int id) {
        try {
            return Db.update("DELETE FROM products WHERE id = ?", id) > 0;
        } catch (SQLException e) {
            Dialogs.dbError("eliminar el producto", e);
            return false;
        }
    }
}
