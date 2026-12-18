package Controllers;

import Models.LineItem;
import Models.Receipt;
import Utils.Dates;
import Utils.Dialogs;
import Utils.Settings;
import Views.ReceiptDialog;
import Views.SettingsPanel;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class SettingsController implements Refreshable {

    private final SettingsPanel v;
    /** Campos adicionales de cada sistema: clave de configuracion -> campo. */
    private final Map<String, JTextField> extra;
    private final Map<String, String> extraDefaults;

    public SettingsController(SettingsPanel v, Map<String, JTextField> extra, Map<String, String> extraDefaults) {
        this.v = v;
        this.extra = extra;
        this.extraDefaults = extraDefaults;
        v.btn_set_save.addActionListener(e -> save());
        v.btn_set_test.addActionListener(e -> testTicket());
    }

    @Override
    public void refresh() {
        Settings.reload();
        v.txt_set_name.setText(Settings.businessName());
        v.txt_set_address.setText(Settings.address());
        v.txt_set_phone.setText(Settings.phone());
        v.txt_set_rfc.setText(Settings.rfc());
        v.txt_set_footer.setText(Settings.footer());
        v.cmb_set_paper.setSelectedIndex(Settings.paperMm() == 58 ? 1 : 0);
        v.txt_set_iva.setText(Settings.ivaRate().stripTrailingZeros().toPlainString());
        for (Map.Entry<String, JTextField> e : extra.entrySet()) {
            e.getValue().setText(Settings.get(e.getKey(), extraDefaults.getOrDefault(e.getKey(), "")));
        }
    }

    private void save() {
        if (v.txt_set_name.getText().trim().isEmpty()) {
            Dialogs.warning("El nombre del negocio es obligatorio.");
            return;
        }
        BigDecimal iva;
        try {
            iva = new BigDecimal(v.txt_set_iva.getText().trim().isEmpty() ? "0" : v.txt_set_iva.getText().trim());
            if (iva.signum() < 0 || iva.compareTo(new BigDecimal("100")) > 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            Dialogs.warning("El IVA debe ser un número entre 0 y 100.");
            return;
        }
        Map<String, String> values = new LinkedHashMap<>();
        values.put(Settings.NAME, v.txt_set_name.getText());
        values.put(Settings.ADDRESS, v.txt_set_address.getText());
        values.put(Settings.PHONE, v.txt_set_phone.getText());
        values.put(Settings.RFC, v.txt_set_rfc.getText().toUpperCase());
        values.put(Settings.FOOTER, v.txt_set_footer.getText());
        values.put(Settings.PAPER, v.cmb_set_paper.getSelectedIndex() == 1 ? "58" : "80");
        values.put(Settings.IVA, iva.toPlainString());
        for (Map.Entry<String, JTextField> e : extra.entrySet()) {
            String val = e.getValue().getText().trim();
            try {
                if (Integer.parseInt(val) < 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                Dialogs.warning("Escriba un número entero válido en todos los campos numéricos.");
                e.getValue().requestFocusInWindow();
                return;
            }
            values.put(e.getKey(), val);
        }
        try {
            Settings.save(values);
            MainController.refreshBranding();
            Dialogs.info("Configuración guardada.");
        } catch (SQLException e) {
            Dialogs.dbError("guardar la configuración", e);
        }
    }

    private void testTicket() {
        Receipt r = new Receipt();
        r.setTitle("TICKET DE PRUEBA");
        r.setDate(Dates.format(java.time.LocalDateTime.now()));
        r.setEmployee(Models.Session.getFullName());
        r.getItems().add(new LineItem(0, "Producto de ejemplo", 2, new BigDecimal("25.50")));
        r.getItems().add(new LineItem(0, "Otro producto con nombre largo para ver el ajuste de linea", 1,
                new BigDecimal("120.00")));
        r.setPaymentMethod("Efectivo");
        r.setAmountPaid(new BigDecimal("200.00"));
        r.setChange(new BigDecimal("29.00"));
        ReceiptDialog.show(SwingUtilities.getWindowAncestor(v), r);
    }
}
