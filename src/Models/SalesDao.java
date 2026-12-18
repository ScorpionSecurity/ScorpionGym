package Models;

import Utils.Dates;
import Utils.Dialogs;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SalesDao {

    /**
     * Registra la venta completa en una transaccion: encabezado, detalles y
     * descuento de existencias. Si un producto no alcanza, no se guarda nada.
     */
    public int register(int userId, List<LineItem> items, Payment pay)
            throws SQLException, BusinessException {
        if (items.isEmpty()) {
            throw new BusinessException("La venta no tiene productos.");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (LineItem i : items) {
            total = total.add(i.getSubtotal());
        }
        final BigDecimal fTotal = total;
        return Db.transaction(conn -> {
            int saleId = Db.insert(conn, "INSERT INTO sales (user_id, total, payment_method, amount_paid, "
                    + "change_given, sale_date) VALUES (?,?,?,?,?,?)", userId, fTotal, pay.getMethod(),
                    pay.getAmountPaid(), pay.getChange(), Db.now());
            for (LineItem i : items) {
                int n = Db.update(conn, "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?",
                        i.getQuantity(), i.getProductId(), i.getQuantity());
                if (n == 0) {
                    throw new BusinessException("No hay existencia suficiente de \"" + i.getProductName() + "\".");
                }
                Db.update(conn, "INSERT INTO sale_details (sale_id, product_id, quantity, price, cost, subtotal) "
                        + "SELECT ?, id, ?, ?, cost_price, ? FROM products WHERE id = ?", saleId, i.getQuantity(),
                        i.getPrice(), i.getSubtotal(), i.getProductId());
            }
            return saleId;
        });
    }

    /** Cancela una venta y regresa las existencias. */
    public boolean cancel(int saleId, int userId) {
        try {
            return Db.transaction(conn -> {
                int n = Db.update(conn, "UPDATE sales SET status = 'Cancelada' WHERE id = ? AND status = 'Pagada' AND ? > 0",
                        saleId, userId);
                if (n == 0) {
                    throw new BusinessException("La venta ya estaba cancelada.");
                }
                Db.update(conn, "UPDATE products p JOIN sale_details d ON d.product_id = p.id "
                        + "SET p.stock = p.stock + d.quantity WHERE d.sale_id = ?", saleId);
                return true;
            });
        } catch (BusinessException e) {
            Dialogs.warning(e.getMessage());
        } catch (SQLException e) {
            Dialogs.dbError("cancelar la venta", e);
        }
        return false;
    }

    public Receipt receipt(int saleId) {
        Receipt r = new Receipt();
        try {
            Object[] h = Db.one("SELECT s.id, s.sale_date, NULL, u.full_name, s.payment_method, s.amount_paid, "
                    + "s.change_given, s.status, NULL, NULL FROM sales s "
                    + "JOIN users u ON u.id = s.user_id WHERE s.id = ?", saleId);
            if (h == null) {
                return r;
            }
            r.setTitle("TICKET DE VENTA");
            r.setFolio(((Number) h[0]).intValue());
            r.setDate(Dates.format(toTs(h[1])));

            if (h[9] != null && !String.valueOf(h[9]).isEmpty()) {
                r.addInfo("RFC cliente:", String.valueOf(h[9]));
            }
            r.setEmployee(String.valueOf(h[3]));
            r.setPaymentMethod(String.valueOf(h[4]));
            r.setAmountPaid((BigDecimal) h[5]);
            r.setChange((BigDecimal) h[6]);
            if ("Cancelada".equals(h[7])) {
                r.setStatus("Cancelada");
            }
            for (Object[] d : Db.query("SELECT d.product_id, p.name, d.quantity, d.price FROM sale_details d "
                    + "JOIN products p ON p.id = d.product_id WHERE d.sale_id = ? ORDER BY d.id", saleId)) {
                r.getItems().add(new LineItem(((Number) d[0]).intValue(), String.valueOf(d[1]),
                        ((Number) d[2]).intValue(), (BigDecimal) d[3]));
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar el ticket", e);
        }
        return r;
    }

    static Timestamp toTs(Object o) {
        if (o instanceof Timestamp) {
            return (Timestamp) o;
        }
        if (o instanceof java.time.LocalDateTime) {
            return Timestamp.valueOf((java.time.LocalDateTime) o);
        }
        return null;
    }

    // ------------------------------------------------------------ reportes
    private static Timestamp start(LocalDate d) {
        return Timestamp.valueOf(d.atStartOfDay());
    }

    private static Timestamp end(LocalDate d) {
        return Timestamp.valueOf(d.plusDays(1).atStartOfDay());
    }

    /** Folio, Fecha, Cliente, Cajero, Forma de pago, Total, Estado. */
    public List<Object[]> salesBetween(LocalDate from, LocalDate to) {
        List<Object[]> out = new ArrayList<>();
        try {
            for (Object[] r : Db.query("SELECT s.id, s.sale_date, 'Mostrador', u.full_name, s.payment_method, s.total, "
                    + "s.status FROM sales s JOIN users u ON u.id = s.user_id "
                    + "WHERE s.sale_date >= ? AND s.sale_date < ? ORDER BY s.id DESC", start(from), end(to))) {
                out.add(new Object[]{r[0], Dates.format(toTs(r[1])), r[2], r[3], r[4], r[5], r[6]});
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar las ventas", e);
        }
        return out;
    }

    /** Codigo, Producto, Cantidad, Importe, Ganancia. */
    public List<Object[]> topProducts(LocalDate from, LocalDate to) {
        try {
            return Db.query("SELECT p.barcode, p.name, SUM(d.quantity), SUM(d.subtotal), "
                    + "SUM(d.subtotal - d.cost * d.quantity) FROM sale_details d JOIN sales s ON s.id = d.sale_id "
                    + "JOIN products p ON p.id = d.product_id WHERE s.status = 'Pagada' AND s.sale_date >= ? "
                    + "AND s.sale_date < ? GROUP BY p.id, p.barcode, p.name ORDER BY SUM(d.quantity) DESC",
                    start(from), end(to));
        } catch (SQLException e) {
            Dialogs.dbError("consultar los productos más vendidos", e);
            return new ArrayList<>();
        }
    }

    /** Cajero, Ventas, Total. */
    public List<Object[]> byCashier(LocalDate from, LocalDate to) {
        try {
            return Db.query("SELECT u.full_name, COUNT(*), SUM(s.total) FROM sales s JOIN users u ON u.id = s.user_id "
                    + "WHERE s.status = 'Pagada' AND s.sale_date >= ? AND s.sale_date < ? GROUP BY u.id, u.full_name "
                    + "ORDER BY SUM(s.total) DESC", start(from), end(to));
        } catch (SQLException e) {
            Dialogs.dbError("consultar las ventas por cajero", e);
            return new ArrayList<>();
        }
    }

    /** Codigo, Producto, Categoria, Existencia, Minimo. */
    public List<Object[]> lowStock() {
        try {
            return Db.query("SELECT p.barcode, p.name, '', p.stock, p.min_stock FROM products p "
                    + "WHERE p.active = 1 AND p.stock <= p.min_stock "
                    + "ORDER BY p.stock, p.name");
        } catch (SQLException e) {
            Dialogs.dbError("consultar el stock bajo", e);
            return new ArrayList<>();
        }
    }

    /** Ventas del dia para el corte: Folio, Hora, Concepto, Cliente, Atendio, Pago, Total, Estado, Ganancia. */
    public List<Object[]> dayMovements(LocalDate day) {
        List<Object[]> out = new ArrayList<>();
        try {
            for (Object[] r : Db.query("SELECT s.id, s.sale_date, 'Mostrador', u.full_name, s.payment_method, s.total, "
                    + "s.status, (SELECT COALESCE(SUM(d.subtotal - d.cost * d.quantity), 0) FROM sale_details d "
                    + "WHERE d.sale_id = s.id) FROM sales s "
                    + "JOIN users u ON u.id = s.user_id WHERE s.sale_date >= ? AND s.sale_date < ? ORDER BY s.id",
                    start(day), end(day))) {
                Timestamp ts = toTs(r[1]);
                out.add(new Object[]{r[0], ts == null ? "" : ts.toLocalDateTime().format(Dates.TIME), "Venta de productos",
                    r[2], r[3], r[4], r[5], r[6], r[7]});
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar el corte de caja", e);
        }
        return out;
    }

    public void saveCut(LocalDate day, int userId, BigDecimal opening, BigDecimal cash, BigDecimal card,
            BigDecimal transfer, BigDecimal total) {
        try {
            Db.update("INSERT INTO cash_cuts (cut_date, user_id, opening_cash, cash_total, card_total, transfer_total, "
                    + "grand_total) VALUES (?,?,?,?,?,?,?)", java.sql.Date.valueOf(day), userId, opening, cash, card,
                    transfer, total);
        } catch (SQLException e) {
            Dialogs.dbError("guardar el corte de caja", e);
        }
    }
}
