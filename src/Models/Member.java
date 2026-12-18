package Models;

import java.time.LocalDate;

/** Socio con el estado de su membresia actual. */
public class Member {

    public int id;
    public String fullName;
    public String phone;
    public String email;
    public LocalDate birthDate;
    public String emergencyContact;
    public String notes;
    public boolean active = true;
    /** Datos de la membresia vigente o la ultima (pueden ser null). */
    public String planName;
    public LocalDate startDate;
    public LocalDate endDate;
    public java.time.LocalDateTime lastVisit;

    public static final String VIGENTE = "Vigente";
    public static final String POR_VENCER = "Por vencer";
    public static final String VENCIDA = "Vencida";
    public static final String SIN = "Sin membresía";

    /** Dias que faltan para vencer (negativo si ya vencio), o null si nunca ha pagado. */
    public Long daysLeft() {
        return endDate == null ? null : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), endDate);
    }

    public String status(int warnDays) {
        Long d = daysLeft();
        if (d == null) {
            return SIN;
        }
        if (d < 0) {
            return VENCIDA;
        }
        return d <= warnDays ? POR_VENCER : VIGENTE;
    }
}
