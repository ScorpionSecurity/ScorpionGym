package Utils;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.function.BiFunction;
import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/** Utilidades y estilo uniforme para tablas. */
public final class TableUtil {

    private TableUtil() {
    }

    public static DefaultTableModel clear(JTable table) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        return model;
    }

    /** Id (columna 0) de la fila seleccionada, o null. */
    public static Integer selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        Object v = table.getValueAt(row, 0);
        try {
            return v == null ? null : Integer.valueOf(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String selectedText(JTable table, int column) {
        int row = table.getSelectedRow();
        return row < 0 ? null : String.valueOf(table.getValueAt(row, column));
    }

    /**
     * Estilo: solo lectura, filas alternadas, encabezado oscuro y columnas
     * numericas alineadas a la derecha.
     */
    public static void style(JTable table, int... rightColumns) {
        styleWith(table, null, rightColumns);
    }

    /**
     * Igual que style, pero rowColor puede devolver un color de fondo para la
     * fila (por ejemplo, rojo si el stock es bajo); null = color normal.
     */
    public static void styleWith(JTable table, BiFunction<JTable, Integer, Color> rowColor, int... rightColumns) {
        table.setDefaultEditor(Object.class, null);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.BORDER);
        table.setSelectionBackground(Theme.SELECTION);
        table.setSelectionForeground(Theme.TEXT);
        table.setFont(Theme.font(13, Font.PLAIN));
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new java.awt.Dimension(header.getPreferredSize().width, 32));
        for (int i = 0; i < table.getColumnCount(); i++) {
            boolean right = false;
            for (int c : rightColumns) {
                right |= c == i;
            }
            table.getColumnModel().getColumn(i).setCellRenderer(new Cell(right, rowColor));
        }
    }

    public static void widths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            if (widths[i] > 0) {
                table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }
        }
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, false, false, r, c);
            setBackground(Theme.HEADER_TABLE);
            setForeground(Color.WHITE);
            setFont(Theme.font(13, Font.BOLD));
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            setOpaque(true);
            return this;
        }
    }

    private static final class Cell extends DefaultTableCellRenderer {

        private final BiFunction<JTable, Integer, Color> rowColor;

        Cell(boolean right, BiFunction<JTable, Integer, Color> rowColor) {
            this.rowColor = rowColor;
            setHorizontalAlignment(right ? SwingConstants.RIGHT : SwingConstants.LEFT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            if (!sel) {
                Color custom = rowColor == null ? null : rowColor.apply(t, r);
                setBackground(custom != null ? custom : (r % 2 == 0 ? Color.WHITE : Theme.STRIPE));
                setForeground(Theme.TEXT);
            }
            return this;
        }
    }
}
