package Models;

import Utils.Dates;
import Utils.Dialogs;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MembershipsDao {

    public int charge(int memberId, int planId, LocalDate start, LocalDate end, BigDecimal price, Payment pay, int userId)
            throws SQLException {
        return Db.insert("INSERT INTO memberships (member_id, plan_id, start_date, end_date, price, payment_method, "
                + "amount_paid, change_given, user_id, created) VALUES (?,?,?,?,?,?,?,?,?,?)", memberId, planId,
                java.sql.Date.valueOf(start), java.sql.Date.valueOf(end), price, pay.getMethod(), pay.getAmountPaid(),
                pay.getChange(), userId, Db.now());
    }

    public boolean cancel(int id) {
        try {
            if (Db.update("UPDATE memberships SET status = 'Cancelada' WHERE id = ? AND status = 'Pagada'", id) == 0) {
                Dialogs.warning("El pago ya estaba cancelado.");
                return false;
            }
            return true;
        } catch (SQLException e) {
            Dialogs.dbError("cancelar el pago", e);
            return false;
        }
    }

    public Receipt receipt(int id) {
        Receipt r = new Receipt();
        try {
            Object[] h = Db.one("SELECT ms.id, ms.created, m.full_name, m.id, p.name, ms.start_date, ms.end_date, ms.price, "
                    + "ms.payment_method, ms.amount_paid, ms.change_given, u.full_name, ms.status, p.duration_days "
                    + "FROM memberships ms JOIN members m ON m.id = ms.member_id JOIN plans p ON p.id = ms.plan_id "
                    + "JOIN users u ON u.id = ms.user_id WHERE ms.id = ?", id);
            if (h == null) {
                return r;
            }
            r.setTitle("RECIBO DE MEMBRESÍA");
            r.setFolio(((Number) h[0]).intValue());
            r.setDate(Dates.format((Timestamp) toTs(h[1])));
            r.setPartyLabel("Socio:");
            r.setPartyName(h[2] + " (No. " + h[3] + ")");
            r.addInfo("Plan:", String.valueOf(h[4]));
            r.addInfo("Vigencia:", Dates.format(MembersDao.date(h[5])) + " al " + Dates.format(MembersDao.date(h[6])));
            r.setEmployee(String.valueOf(h[11]));
            r.getItems().add(new LineItem(0, "Membresía " + h[4] + " (" + h[13] + " días)", 1, (BigDecimal) h[7]));
            r.setPaymentMethod(String.valueOf(h[8]));
            r.setAmountPaid((BigDecimal) h[9]);
            r.setChange((BigDecimal) h[10]);
            if ("Cancelada".equals(h[12])) {
                r.setStatus("Cancelada");
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar el recibo", e);
        }
        return r;
    }

    static Timestamp toTs(Object o) {
        if (o instanceof Timestamp) {
            return (Timestamp) o;
        }
        return o instanceof java.time.LocalDateTime ? Timestamp.valueOf((java.time.LocalDateTime) o) : null;
    }

    /** Folio, Pagado el, Plan, Inicio, Fin, Importe, Pago, Estado. */
    public List<Object[]> history(int memberId) {
        List<Object[]> out = new ArrayList<>();
        try {
            for (Object[] r : Db.query("SELECT ms.id, ms.created, p.name, ms.start_date, ms.end_date, ms.price, "
                    + "ms.payment_method, ms.status FROM memberships ms JOIN plans p ON p.id = ms.plan_id "
                    + "WHERE ms.member_id = ? ORDER BY ms.id DESC", memberId)) {
                out.add(new Object[]{r[0], Dates.format(toTs(r[1])), r[2], Dates.format(MembersDao.date(r[3])),
                    Dates.format(MembersDao.date(r[4])), Utils.Money.format((BigDecimal) r[5]), r[6], r[7]});
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar el historial", e);
        }
        return out;
    }

    /** Folio, Fecha, Socio, Plan, Vigencia, Recibio, Pago, Importe, Estado. */
    public List<Object[]> paymentsBetween(LocalDate from, LocalDate to) {
        List<Object[]> out = new ArrayList<>();
        try {
            for (Object[] r : Db.query("SELECT ms.id, ms.created, m.full_name, p.name, ms.start_date, ms.end_date, "
                    + "u.full_name, ms.payment_method, ms.price, ms.status FROM memberships ms "
                    + "JOIN members m ON m.id = ms.member_id JOIN plans p ON p.id = ms.plan_id JOIN users u ON u.id = ms.user_id "
                    + "WHERE ms.created >= ? AND ms.created < ? ORDER BY ms.id DESC",
                    Timestamp.valueOf(from.atStartOfDay()), Timestamp.valueOf(to.plusDays(1).atStartOfDay()))) {
                out.add(new Object[]{r[0], Dates.format(toTs(r[1])), r[2], r[3],
                    Dates.format(MembersDao.date(r[4])) + " - " + Dates.format(MembersDao.date(r[5])), r[6], r[7], r[8], r[9]});
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar los pagos", e);
        }
        return out;
    }

    /** Movimientos de membresias del dia: Folio, Hora, Concepto, Socio, Atendio, Pago, Total, Estado. */
    public List<Object[]> dayMovements(LocalDate day) {
        List<Object[]> out = new ArrayList<>();
        try {
            for (Object[] r : Db.query("SELECT ms.id, ms.created, p.name, m.full_name, u.full_name, ms.payment_method, "
                    + "ms.price, ms.status FROM memberships ms JOIN members m ON m.id = ms.member_id "
                    + "JOIN plans p ON p.id = ms.plan_id JOIN users u ON u.id = ms.user_id "
                    + "WHERE ms.created >= ? AND ms.created < ? ORDER BY ms.created",
                    Timestamp.valueOf(day.atStartOfDay()), Timestamp.valueOf(day.plusDays(1).atStartOfDay()))) {
                Timestamp ts = toTs(r[1]);
                out.add(new Object[]{r[0], ts == null ? "" : ts.toLocalDateTime().format(Dates.TIME),
                    "Membresía " + r[2], r[3], r[4], r[5], r[6], r[7]});
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar las membresías del día", e);
        }
        return out;
    }
}
