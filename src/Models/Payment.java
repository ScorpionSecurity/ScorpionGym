package Models;

import java.math.BigDecimal;

/** Forma de pago de una venta. */
public class Payment {

    public static final String CASH = "Efectivo";
    public static final String CARD = "Tarjeta";
    public static final String TRANSFER = "Transferencia";
    public static final String[] METHODS = {CASH, CARD, TRANSFER};

    private final String method;
    private final BigDecimal amountPaid;
    private final BigDecimal change;

    public Payment(String method, BigDecimal amountPaid, BigDecimal change) {
        this.method = method;
        this.amountPaid = amountPaid;
        this.change = change;
    }

    public String getMethod() { return method; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public BigDecimal getChange() { return change; }
}
