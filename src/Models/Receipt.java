package Models;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Documento imprimible: ticket de venta, recibo de pago, comprobante de
 * compra o corte de caja.
 */
public class Receipt {

    private String title = "TICKET DE VENTA";
    private int folio;
    private String date;
    private String employee;
    private String employeeLabel = "Atendió:";
    private String partyLabel;
    private String partyName;
    private String paymentMethod;
    private BigDecimal amountPaid;
    private BigDecimal change;
    private BigDecimal totalOverride;
    private String totalLabel = "TOTAL:";
    private boolean signature;
    private boolean showTax = true;
    private String status;
    private final List<LineItem> items = new ArrayList<>();
    private final List<String[]> info = new ArrayList<>();
    private final List<String[]> summary = new ArrayList<>();

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getFolio() { return folio; }
    public void setFolio(int folio) { this.folio = folio; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getEmployee() { return employee; }
    public void setEmployee(String employee) { this.employee = employee; }
    public String getEmployeeLabel() { return employeeLabel; }
    public void setEmployeeLabel(String employeeLabel) { this.employeeLabel = employeeLabel; }
    public String getPartyLabel() { return partyLabel; }
    public void setPartyLabel(String partyLabel) { this.partyLabel = partyLabel; }
    public String getPartyName() { return partyName; }
    public void setPartyName(String partyName) { this.partyName = partyName; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public void setAmountPaid(BigDecimal amountPaid) { this.amountPaid = amountPaid; }
    public BigDecimal getChange() { return change; }
    public void setChange(BigDecimal change) { this.change = change; }
    public String getTotalLabel() { return totalLabel; }
    public void setTotalLabel(String totalLabel) { this.totalLabel = totalLabel; }
    public void setTotal(BigDecimal total) { this.totalOverride = total; }
    public boolean isSignature() { return signature; }
    public void setSignature(boolean signature) { this.signature = signature; }
    public boolean isShowTax() { return showTax; }
    public void setShowTax(boolean showTax) { this.showTax = showTax; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<LineItem> getItems() { return items; }
    /** Datos adicionales bajo el encabezado (etiqueta, valor). */
    public List<String[]> getInfo() { return info; }
    /** Renglones de resumen antes del total (etiqueta, valor). */
    public List<String[]> getSummary() { return summary; }

    public void addInfo(String label, String value) {
        info.add(new String[]{label, value == null ? "" : value});
    }

    public void addSummary(String label, String value) {
        summary.add(new String[]{label, value == null ? "" : value});
    }

    public BigDecimal getTotal() {
        if (totalOverride != null) {
            return totalOverride;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (LineItem i : items) {
            total = total.add(i.getSubtotal());
        }
        return total;
    }

    public int getTotalUnits() {
        int n = 0;
        for (LineItem i : items) {
            n += i.getQuantity();
        }
        return n;
    }

    public boolean isEmpty() {
        return folio == 0 && items.isEmpty() && summary.isEmpty();
    }
}
