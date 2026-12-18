package Utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Convierte importes a letra en formato de ticket mexicano: "CIENTO SESENTA PESOS 00/100 M.N." */
public final class NumberToWords {

    private static final String[] UNITS = {"", "UN", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO",
        "NUEVE", "DIEZ", "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISEIS", "DIECISIETE", "DIECIOCHO",
        "DIECINUEVE", "VEINTE", "VEINTIUN", "VEINTIDOS", "VEINTITRES", "VEINTICUATRO", "VEINTICINCO",
        "VEINTISEIS", "VEINTISIETE", "VEINTIOCHO", "VEINTINUEVE"};
    private static final String[] TENS = {"", "", "", "TREINTA", "CUARENTA", "CINCUENTA", "SESENTA", "SETENTA",
        "OCHENTA", "NOVENTA"};
    private static final String[] HUNDREDS = {"", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS",
        "QUINIENTOS", "SEISCIENTOS", "SETECIENTOS", "OCHOCIENTOS", "NOVECIENTOS"};

    private NumberToWords() {
    }

    public static String pesos(BigDecimal amount) {
        BigDecimal value = amount.setScale(2, RoundingMode.HALF_UP).abs();
        long integer = value.longValue();
        int cents = value.remainder(BigDecimal.ONE).movePointRight(2).intValue();
        String words = integer == 0 ? "CERO" : convert(integer);
        String currency = integer == 1 ? "PESO" : "PESOS";
        if (integer >= 1_000_000 && integer % 1_000_000 == 0) {
            currency = "DE PESOS";
        }
        return words + " " + currency + " " + String.format("%02d", cents) + "/100 M.N.";
    }

    private static String convert(long n) {
        if (n >= 1_000_000) {
            long millions = n / 1_000_000;
            long rest = n % 1_000_000;
            String head = millions == 1 ? "UN MILLON" : convert(millions) + " MILLONES";
            return rest == 0 ? head : head + " " + convert(rest);
        }
        if (n >= 1000) {
            long thousands = n / 1000;
            long rest = n % 1000;
            String head = thousands == 1 ? "MIL" : convert(thousands) + " MIL";
            return rest == 0 ? head : head + " " + convert(rest);
        }
        int h = (int) (n / 100);
        int r = (int) (n % 100);
        if (n == 100) {
            return "CIEN";
        }
        String text = HUNDREDS[h];
        String tail;
        if (r < 30) {
            tail = UNITS[r];
        } else {
            tail = TENS[r / 10] + (r % 10 == 0 ? "" : " Y " + UNITS[r % 10]);
        }
        return (text + " " + tail).trim();
    }
}
