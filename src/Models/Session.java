package Models;

/** Usuario que inicio sesion. */
public final class Session {

    public static final String ROLE_ADMIN = "Administrador";

    private static User current;

    private Session() {
    }

    public static void start(User user) {
        current = user;
    }

    public static void clear() {
        current = null;
    }

    public static User getUser() {
        return current;
    }

    public static int getId() {
        return current == null ? 0 : current.getId();
    }

    public static String getFullName() {
        return current == null || current.getFullName() == null ? "" : current.getFullName();
    }

    public static String getRole() {
        return current == null || current.getRole() == null ? "" : current.getRole();
    }

    public static boolean isAdmin() {
        return ROLE_ADMIN.equalsIgnoreCase(getRole());
    }
}
