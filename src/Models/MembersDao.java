package Models;

import Utils.Dialogs;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MembersDao {

    /** Socio + plan y fechas de la membresia pagada que vence mas tarde + ultima visita. */
    private static final String SELECT = "SELECT m.id, m.full_name, m.phone, m.email, m.birth_date, m.emergency_contact, "
            + "m.notes, m.active, p.name, ms.start_date, ms.end_date, "
            + "(SELECT MAX(a.check_in) FROM attendance a WHERE a.member_id = m.id) "
            + "FROM members m LEFT JOIN memberships ms ON ms.id = (SELECT x.id FROM memberships x "
            + "WHERE x.member_id = m.id AND x.status = 'Pagada' ORDER BY x.end_date DESC, x.id DESC LIMIT 1) "
            + "LEFT JOIN plans p ON p.id = ms.plan_id ";

    static LocalDate date(Object o) {
        if (o instanceof java.sql.Date) {
            return ((java.sql.Date) o).toLocalDate();
        }
        return o instanceof LocalDate ? (LocalDate) o : null;
    }

    static java.time.LocalDateTime dateTime(Object o) {
        if (o instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) o).toLocalDateTime();
        }
        return o instanceof java.time.LocalDateTime ? (java.time.LocalDateTime) o : null;
    }

    private static Member map(Object[] r) {
        Member m = new Member();
        m.id = ((Number) r[0]).intValue();
        m.fullName = String.valueOf(r[1]);
        m.phone = r[2] == null ? "" : r[2].toString();
        m.email = r[3] == null ? "" : r[3].toString();
        m.birthDate = date(r[4]);
        m.emergencyContact = r[5] == null ? "" : r[5].toString();
        m.notes = r[6] == null ? "" : r[6].toString();
        m.active = r[7] instanceof Boolean ? (Boolean) r[7] : ((Number) r[7]).intValue() == 1;
        m.planName = r[8] == null ? null : r[8].toString();
        m.startDate = date(r[9]);
        m.endDate = date(r[10]);
        m.lastVisit = dateTime(r[11]);
        return m;
    }

    public List<Member> list(String filter) {
        List<Member> out = new ArrayList<>();
        String f = filter == null ? "" : filter.trim();
        try {
            List<Object[]> rows = f.isEmpty()
                    ? Db.query(SELECT + "ORDER BY m.full_name LIMIT 2000")
                    : Db.query(SELECT + "WHERE m.full_name LIKE ? OR m.phone LIKE ? OR CAST(m.id AS CHAR) = ? "
                            + "ORDER BY m.full_name LIMIT 2000", "%" + f + "%", "%" + f + "%", f);
            for (Object[] r : rows) {
                out.add(map(r));
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar los socios", e);
        }
        return out;
    }

    public Member find(int id) {
        try {
            Object[] r = Db.one(SELECT + "WHERE m.id = ?", id);
            return r == null ? null : map(r);
        } catch (SQLException e) {
            Dialogs.dbError("buscar el socio", e);
            return null;
        }
    }

    /** Busca por numero exacto o telefono exacto; si no, devuelve null. */
    public Member findExact(String text) {
        String t = text.trim();
        try {
            Object[] r = Db.one(SELECT + "WHERE CAST(m.id AS CHAR) = ? OR m.phone = ? ORDER BY m.id LIMIT 1", t, t);
            return r == null ? null : map(r);
        } catch (SQLException e) {
            Dialogs.dbError("buscar el socio", e);
            return null;
        }
    }

    /** Filas para la ventana de busqueda: Num, Socio, Telefono, Vence. */
    public List<Object[]> searchRows(String text) {
        List<Object[]> rows = new ArrayList<>();
        for (Member m : list(text)) {
            if (m.active) {
                rows.add(new Object[]{m.id, m.fullName, m.phone, Utils.Dates.format(m.endDate)});
            }
        }
        return rows;
    }

    public int save(Member m) {
        try {
            java.sql.Date birth = m.birthDate == null ? null : java.sql.Date.valueOf(m.birthDate);
            if (m.id == 0) {
                return Db.insert("INSERT INTO members (full_name, phone, email, birth_date, emergency_contact, notes, active) "
                        + "VALUES (?,?,?,?,?,?,?)", m.fullName, m.phone, m.email, birth, m.emergencyContact, m.notes, m.active);
            }
            Db.update("UPDATE members SET full_name=?, phone=?, email=?, birth_date=?, emergency_contact=?, notes=?, "
                    + "active=? WHERE id=?", m.fullName, m.phone, m.email, birth, m.emergencyContact, m.notes, m.active, m.id);
            return m.id;
        } catch (SQLException e) {
            Dialogs.dbError("guardar el socio", e);
            return 0;
        }
    }

    public boolean delete(int id) {
        try {
            return Db.update("DELETE FROM members WHERE id = ?", id) > 0;
        } catch (SQLException e) {
            Dialogs.dbError("eliminar el socio", e);
            return false;
        }
    }
}
