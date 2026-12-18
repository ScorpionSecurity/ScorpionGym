package Controllers;

import Models.PlansDao;
import Utils.Dialogs;
import Utils.Money;
import Utils.TableUtil;
import Utils.Theme;
import Utils.Validator;
import Views.PlansPanel;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import javax.swing.table.DefaultTableModel;

public class PlansController implements Refreshable {

    private final PlansPanel v;
    private final PlansDao dao = new PlansDao();
    private int currentId = 0;

    public PlansController(PlansPanel v) {
        this.v = v;
        TableUtil.styleWith(v.tbl_plans, (t, r) -> "Inactivo".equals(t.getValueAt(r, 6)) ? Theme.STRIPE : null, 2, 3, 5);
        TableUtil.widths(v.tbl_plans, 45, 200, 60, 90, 360, 110, 80);
        v.btn_plan_save.addActionListener(e -> save());
        v.btn_plan_delete.addActionListener(e -> delete());
        v.btn_plan_clear.addActionListener(e -> clear());
        v.tbl_plans.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int r = v.tbl_plans.getSelectedRow();
                if (r < 0) {
                    return;
                }
                currentId = Integer.parseInt(v.tbl_plans.getValueAt(r, 0).toString());
                v.txt_plan_id.setText(String.valueOf(currentId));
                v.txt_plan_name.setText(String.valueOf(v.tbl_plans.getValueAt(r, 1)));
                v.txt_plan_days.setText(String.valueOf(v.tbl_plans.getValueAt(r, 2)));
                v.txt_plan_price.setText(String.valueOf(v.tbl_plans.getValueAt(r, 3)));
                Object d = v.tbl_plans.getValueAt(r, 4);
                v.txt_plan_desc.setText(d == null ? "" : d.toString());
                v.chk_plan_active.setSelected("Activo".equals(v.tbl_plans.getValueAt(r, 6)));
            }
        });
    }

    @Override
    public void refresh() {
        clear();
        load();
    }

    private void load() {
        DefaultTableModel m = TableUtil.clear(v.tbl_plans);
        for (Object[] r : dao.list(false)) {
            boolean active = r[6] instanceof Boolean ? (Boolean) r[6] : ((Number) r[6]).intValue() == 1;
            m.addRow(new Object[]{r[0], r[1], r[2], Money.format((BigDecimal) r[3]), r[4], r[5], active ? "Activo" : "Inactivo"});
        }
    }

    private void clear() {
        currentId = 0;
        v.txt_plan_id.setText("Nuevo");
        v.txt_plan_name.setText("");
        v.txt_plan_days.setText("30");
        v.txt_plan_price.setText("");
        v.txt_plan_desc.setText("");
        v.chk_plan_active.setSelected(true);
        v.tbl_plans.clearSelection();
    }

    private void save() {
        String name = Validator.text(v.txt_plan_name);
        Integer days = Validator.positiveInt(v.txt_plan_days.getText());
        BigDecimal price = Validator.positiveMoney(v.txt_plan_price.getText());
        if (name.isEmpty()) {
            Dialogs.warning("Escriba el nombre del plan.");
            return;
        }
        if (days == null) {
            Dialogs.warning("La duración debe ser un número de días mayor que 0.");
            return;
        }
        if (price == null) {
            Dialogs.warning("El precio debe ser mayor que 0 con máximo 2 decimales.");
            return;
        }
        if (dao.save(currentId, name, days, price, Validator.text(v.txt_plan_desc), v.chk_plan_active.isSelected())) {
            Dialogs.info("Plan guardado.");
            clear();
            load();
        }
    }

    private void delete() {
        if (currentId == 0) {
            Dialogs.warning("Seleccione un plan de la tabla.");
            return;
        }
        if (Dialogs.confirm("¿Eliminar el plan \"" + v.txt_plan_name.getText() + "\"?\n"
                + "Si ya se vendió no podrá eliminarse; desmarque \"Activo\" en su lugar.") && dao.delete(currentId)) {
            clear();
            load();
        }
    }
}
