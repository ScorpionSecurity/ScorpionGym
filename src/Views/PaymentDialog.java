package Views;

import Models.Payment;
import Utils.Money;
import Utils.Validator;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Ventana de cobro: forma de pago, efectivo recibido y cambio.
 */
public class PaymentDialog extends JDialog {

    private static final Color OK = new Color(20, 120, 40);
    private static final Color ERROR = new Color(180, 30, 30);

    private final BigDecimal total;
    private final JComboBox<String> method = new JComboBox<>(Payment.METHODS);
    private final JTextField received = new JTextField(10);
    private final JLabel change = new JLabel("$0.00", SwingConstants.RIGHT);
    private final JLabel receivedLabel = new JLabel("Efectivo recibido:");
    private final JButton accept = new JButton("Cobrar");
    private Payment result;

    private PaymentDialog(Window owner, String customer, BigDecimal total) {
        super(owner, "Cobrar", ModalityType.APPLICATION_MODAL);
        this.total = total;

        JLabel totalLabel = new JLabel("$" + Money.format(total), SwingConstants.RIGHT);
        totalLabel.setFont(new Font("SansSerif", Font.BOLD, 30));
        change.setFont(new Font("SansSerif", Font.BOLD, 20));
        received.setFont(new Font("SansSerif", Font.BOLD, 18));
        received.setHorizontalAlignment(JTextField.RIGHT);
        method.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 4);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        form.add(new JLabel(customer), c);
        c.gridwidth = 1; c.gridy++;
        form.add(new JLabel("Total a pagar:"), c);
        c.gridx = 1; c.weightx = 1;
        form.add(totalLabel, c);
        c.gridx = 0; c.gridy++; c.weightx = 0;
        form.add(new JLabel("Forma de pago:"), c);
        c.gridx = 1;
        form.add(method, c);
        c.gridx = 0; c.gridy++;
        form.add(receivedLabel, c);
        c.gridx = 1;
        form.add(received, c);
        c.gridx = 0; c.gridy++;
        form.add(new JLabel("Cambio:"), c);
        c.gridx = 1;
        form.add(change, c);

        JButton cancel = new JButton("Cancelar");
        Utils.Theme.button(accept, Utils.Theme.SUCCESS);
        Utils.Theme.secondary(cancel);
        accept.setPreferredSize(new java.awt.Dimension(120, 36));
        cancel.setPreferredSize(new java.awt.Dimension(110, 36));
        JPanel buttons = new JPanel();
        buttons.add(accept);
        buttons.add(cancel);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);

        method.addActionListener(e -> onMethodChange());
        received.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override
            public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        received.addActionListener(e -> confirm());
        accept.addActionListener(e -> confirm());
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(accept);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        refresh();
        pack();
        setMinimumSize(getSize());
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /**
     * Muestra la ventana de cobro.
     *
     * @return la forma de pago elegida, o null si el usuario cancelo
     */
    public static Payment ask(Window owner, String customer, BigDecimal total) {
        PaymentDialog d = new PaymentDialog(owner, customer, total);
        d.setVisible(true);
        return d.result;
    }

    private boolean isCash() {
        return Payment.CASH.equals(method.getSelectedItem());
    }

    private void onMethodChange() {
        boolean cash = isCash();
        received.setEnabled(cash);
        receivedLabel.setEnabled(cash);
        if (!cash) {
            received.setText("");
        } else {
            received.requestFocusInWindow();
        }
        refresh();
    }

    private BigDecimal receivedAmount() {
        String text = received.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        BigDecimal v = Validator.positiveMoney(text);
        return v;
    }

    private void refresh() {
        if (!isCash()) {
            change.setText("$0.00");
            change.setForeground(OK);
            accept.setEnabled(true);
            return;
        }
        BigDecimal r = receivedAmount();
        if (r == null) {
            change.setText(received.getText().trim().isEmpty() ? "$0.00" : "Importe no valido");
            change.setForeground(ERROR);
            accept.setEnabled(false);
        } else if (r.compareTo(total) < 0) {
            change.setText("Faltan $" + Money.format(total.subtract(r)));
            change.setForeground(ERROR);
            accept.setEnabled(false);
        } else {
            change.setText("$" + Money.format(r.subtract(total)));
            change.setForeground(OK);
            accept.setEnabled(true);
        }
    }

    private void confirm() {
        if (!accept.isEnabled()) {
            return;
        }
        if (isCash()) {
            BigDecimal r = receivedAmount();
            result = new Payment(Payment.CASH, Money.of(r), Money.of(r.subtract(total)));
        } else {
            result = new Payment((String) method.getSelectedItem(), Money.of(total), Money.of(0));
        }
        dispose();
    }
}
