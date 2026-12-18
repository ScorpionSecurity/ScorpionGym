package Models;

import Utils.Dates;
import Utils.Dialogs;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AttendanceDao {

    public boolean register(int memberId, int userId) {
        try {
            Db.update("INSERT INTO attendance (member_id, user_id, check_in) VALUES (?, ?, ?)", memberId, userId, Db.now());
            return true;
        } catch (SQLException e) {
            Dialogs.dbError("registrar la entrada", e);
            return false;
        }
    }

    /** Hora, Socio, Plan, Vence (del dia indicado, mas recientes primero). */
    public List<Object[]> day(LocalDate d) {
        List<Object[]> out = new ArrayList<>();
        try {
            for (Object[] r : Db.query("SELECT a.check_in, m.full_name, p.name, ms.end_date FROM attendance a "
                    + "JOIN members m ON m.id = a.member_id LEFT JOIN memberships ms ON ms.id = (SELECT x.id FROM memberships x "
                    + "WHERE x.member_id = m.id AND x.status = 'Pagada' ORDER BY x.end_date DESC LIMIT 1) "
                    + "LEFT JOIN plans p ON p.id = ms.plan_id WHERE a.check_in >= ? AND a.check_in < ? ORDER BY a.id DESC",
                    Timestamp.valueOf(d.atStartOfDay()), Timestamp.valueOf(d.plusDays(1).atStartOfDay()))) {
                Timestamp ts = MembershipsDao.toTs(r[0]);
                out.add(new Object[]{ts == null ? "" : ts.toLocalDateTime().format(Dates.TIME), r[1],
                    r[2] == null ? "-" : r[2], Dates.format(MembersDao.date(r[3]))});
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar las entradas", e);
        }
        return out;
    }

    /** Fecha, Socio, Telefono, Registro. */
    public List<Object[]> between(LocalDate from, LocalDate to) {
        List<Object[]> out = new ArrayList<>();
        try {
            for (Object[] r : Db.query("SELECT a.check_in, m.id, m.full_name, m.phone, u.full_name FROM attendance a "
                    + "JOIN members m ON m.id = a.member_id JOIN users u ON u.id = a.user_id "
                    + "WHERE a.check_in >= ? AND a.check_in < ? ORDER BY a.id DESC",
                    Timestamp.valueOf(from.atStartOfDay()), Timestamp.valueOf(to.plusDays(1).atStartOfDay()))) {
                out.add(new Object[]{Dates.format(MembershipsDao.toTs(r[0])), r[1], r[2], r[3], r[4]});
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar las asistencias", e);
        }
        return out;
    }
}
