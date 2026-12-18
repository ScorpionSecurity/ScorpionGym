package Models;

import Utils.Dialogs;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UsersDao {

    private final ConnectionMySQL cn = new ConnectionMySQL();

    /** @return usuario autenticado y activo, o null si las credenciales no coinciden. */
    public User login(String username, String password) throws SQLException {
        try (Connection conn = cn.getConnection();
             PreparedStatement pst = conn.prepareStatement("SELECT * FROM users WHERE username = ? AND active = 1")) {
            pst.setString(1, username);
            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String stored = rs.getString("password");
                if (!PasswordUtil.verify(password, stored)) {
                    return null;
                }
                User u = map(rs);
                if (!PasswordUtil.isHashed(stored)) {
                    try (PreparedStatement up = conn.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
                        up.setString(1, PasswordUtil.hash(password));
                        up.setInt(2, u.getId());
                        up.executeUpdate();
                    } catch (SQLException e) {
                        Logger.getLogger("Scorpion").log(Level.WARNING, "No se pudo cifrar la contraseña", e);
                    }
                }
                return u;
            }
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setFullName(rs.getString("full_name"));
        u.setUsername(rs.getString("username"));
        u.setRole(rs.getString("role"));
        u.setPhone(rs.getString("phone"));
        u.setEmail(rs.getString("email"));
        u.setActive(rs.getBoolean("active"));
        return u;
    }

    public List<User> list(String filter) {
        List<User> list = new ArrayList<>();
        String f = filter == null ? "" : filter.trim();
        String sql = "SELECT * FROM users" + (f.isEmpty() ? "" : " WHERE full_name LIKE ? OR username LIKE ?")
                + " ORDER BY active DESC, full_name";
        try (Connection conn = cn.getConnection(); PreparedStatement pst = conn.prepareStatement(sql)) {
            if (!f.isEmpty()) {
                pst.setString(1, "%" + f + "%");
                pst.setString(2, "%" + f + "%");
            }
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            Dialogs.dbError("consultar los usuarios", e);
        }
        return list;
    }

    public boolean save(User u) {
        boolean isNew = u.getId() == 0;
        boolean changePwd = u.getPassword() != null && !u.getPassword().isEmpty();
        String sql = isNew
                ? "INSERT INTO users (full_name, username, role, phone, email, active, password) VALUES (?,?,?,?,?,?,?)"
                : "UPDATE users SET full_name=?, username=?, role=?, phone=?, email=?, active=?"
                + (changePwd ? ", password=?" : "") + " WHERE id=?";
        try (Connection conn = cn.getConnection(); PreparedStatement pst = conn.prepareStatement(sql)) {
            int i = 1;
            pst.setString(i++, u.getFullName());
            pst.setString(i++, u.getUsername());
            pst.setString(i++, u.getRole());
            pst.setString(i++, u.getPhone());
            pst.setString(i++, u.getEmail());
            pst.setBoolean(i++, u.isActive());
            if (isNew || changePwd) {
                pst.setString(i++, PasswordUtil.hash(u.getPassword()));
            }
            if (!isNew) {
                pst.setInt(i, u.getId());
            }
            pst.executeUpdate();
            return true;
        } catch (SQLException e) {
            Dialogs.dbError("guardar el usuario", e);
            return false;
        }
    }

    public boolean delete(int id) {
        try (Connection conn = cn.getConnection();
             PreparedStatement pst = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
            pst.setInt(1, id);
            return pst.executeUpdate() > 0;
        } catch (SQLException e) {
            Dialogs.dbError("eliminar el usuario", e);
            return false;
        }
    }

    public int countActiveAdmins(int excludingId) {
        try (Connection conn = cn.getConnection();
             PreparedStatement pst = conn.prepareStatement(
                     "SELECT COUNT(*) FROM users WHERE role = ? AND active = 1 AND id <> ?")) {
            pst.setString(1, Session.ROLE_ADMIN);
            pst.setInt(2, excludingId);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            Dialogs.dbError("verificar los administradores", e);
            return -1;
        }
    }

    public boolean changePassword(int id, String current, String newPassword) {
        try (Connection conn = cn.getConnection()) {
            try (PreparedStatement pst = conn.prepareStatement("SELECT password FROM users WHERE id = ?")) {
                pst.setInt(1, id);
                try (ResultSet rs = pst.executeQuery()) {
                    if (!rs.next() || !PasswordUtil.verify(current, rs.getString(1))) {
                        Dialogs.warning("La contraseña actual no es correcta.");
                        return false;
                    }
                }
            }
            try (PreparedStatement pst = conn.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
                pst.setString(1, PasswordUtil.hash(newPassword));
                pst.setInt(2, id);
                return pst.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            Dialogs.dbError("cambiar la contraseña", e);
            return false;
        }
    }
}
