package Models;

import Utils.Dialogs;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PlansDao {

    /** Id, Plan, Dias, Precio, Descripcion, Socios activos, Activo. */
    public List<Object[]> list(boolean onlyActive) {
        try {
            return Db.query("SELECT p.id, p.name, p.duration_days, p.price, p.description, "
                    + "(SELECT COUNT(DISTINCT ms.member_id) FROM memberships ms WHERE ms.plan_id = p.id "
                    + "AND ms.status = 'Pagada' AND ms.end_date >= ?), p.active FROM plans p "
                    + (onlyActive ? "WHERE p.active = 1 " : "") + "ORDER BY p.duration_days, p.price",
                    java.sql.Date.valueOf(java.time.LocalDate.now()));
        } catch (SQLException e) {
            Dialogs.dbError("consultar los planes", e);
            return new ArrayList<>();
        }
    }

    public boolean save(int id, String name, int days, BigDecimal price, String desc, boolean active) {
        try {
            if (id == 0) {
                Db.update("INSERT INTO plans (name, duration_days, price, description, active) VALUES (?,?,?,?,?)",
                        name, days, price, desc, active);
            } else {
                Db.update("UPDATE plans SET name=?, duration_days=?, price=?, description=?, active=? WHERE id=?",
                        name, days, price, desc, active, id);
            }
            return true;
        } catch (SQLException e) {
            Dialogs.dbError("guardar el plan", e);
            return false;
        }
    }

    public boolean delete(int id) {
        try {
            return Db.update("DELETE FROM plans WHERE id = ?", id) > 0;
        } catch (SQLException e) {
            Dialogs.dbError("eliminar el plan", e);
            return false;
        }
    }
}
