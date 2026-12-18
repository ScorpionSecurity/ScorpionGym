package Views;

import Utils.TableUtil;
import Utils.Theme;
import java.awt.BorderLayout;
import java.awt.Window;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.table.DefaultTableModel;

/**
 * Ventana de busqueda: escriba para filtrar y elija con doble clic o Enter.
 */
public class SearchDialog extends JDialog {

    private final JTextField field = new JTextField();
    private final JTable table = new JTable();
    private final Function<String, List<Object[]>> query;
    private Object[] result;

    private SearchDialog(Window owner, String title, String[] columns, Function<String, List<Object[]>> query,
            String initial) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.query = query;
        table.setModel(new DefaultTableModel(columns, 0));
        TableUtil.style(table);
        field.setFont(Theme.font(16, java.awt.Font.PLAIN));
        field.setText(initial == null ? "" : initial);

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));
        JLabel hint = new JLabel("Escriba para buscar. Doble clic o Enter para elegir. Esc para cerrar.");
        hint.setForeground(Theme.MUTED);
        top.add(hint, BorderLayout.NORTH);
        top.add(field, BorderLayout.CENTER);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12),
                BorderFactory.createLineBorder(Theme.BORDER)));
        JButton choose = new JButton("Elegir");
        Theme.button(choose, Theme.ACCENT);
        JPanel south = new JPanel();
        south.add(choose);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(top, BorderLayout.NORTH);
        getContentPane().add(scroll, BorderLayout.CENTER);
        getContentPane().add(south, BorderLayout.SOUTH);

        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DOWN && table.getRowCount() > 0) {
                    table.requestFocusInWindow();
                    table.setRowSelectionInterval(0, 0);
                } else if (e.getKeyCode() != KeyEvent.VK_ENTER) {
                    refresh();
                }
            }
        });
        field.addActionListener(e -> {
            if (table.getRowCount() > 0) {
                if (table.getSelectedRow() < 0) {
                    table.setRowSelectionInterval(0, 0);
                }
                choose();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    choose();
                }
            }
        });
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "choose");
        table.getActionMap().put("choose", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                choose();
            }
        });
        choose.addActionListener(e -> choose());
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(760, 480);
        setLocationRelativeTo(owner);
        refresh();
    }

    private void refresh() {
        DefaultTableModel model = TableUtil.clear(table);
        for (Object[] row : query.apply(field.getText().trim())) {
            model.addRow(row);
        }
    }

    private void choose() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        result = new Object[table.getColumnCount()];
        for (int c = 0; c < result.length; c++) {
            result[c] = table.getValueAt(row, c);
        }
        dispose();
    }

    /** Muestra la busqueda; devuelve la fila elegida o null. */
    public static Object[] show(Window owner, String title, String[] columns,
            Function<String, List<Object[]>> query, String initial) {
        SearchDialog d = new SearchDialog(owner, title, columns, query, initial);
        d.setVisible(true);
        return d.result;
    }
}
