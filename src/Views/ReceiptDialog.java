package Views;

import Models.Receipt;
import Utils.Dialogs;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;

/**
 * Vista previa del ticket o comprobante con boton para imprimir.
 */
public class ReceiptDialog extends JDialog {

    private static final double SCALE = 1.6;

    private final ReceiptRenderer renderer;
    private final Receipt receipt;

    public ReceiptDialog(Window owner, Receipt receipt) {
        super(owner, title(receipt), ModalityType.APPLICATION_MODAL);
        this.receipt = receipt;
        this.renderer = new ReceiptRenderer(receipt);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel paper = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.scale(SCALE, SCALE);
                renderer.paint(g2, true);
                g2.dispose();
            }
        };
        paper.setBackground(Color.WHITE);
        paper.setPreferredSize(new Dimension((int) Math.ceil(renderer.getWidth() * SCALE),
                (int) Math.ceil(renderer.getHeight() * SCALE)));
        paper.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200)));

        JPanel holder = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 20));
        holder.setBackground(new Color(225, 228, 232));
        holder.add(paper);
        JScrollPane scroll = new JScrollPane(holder);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.setBorder(null);

        JButton print = new JButton("Imprimir");
        JButton close = new JButton("Cerrar");
        print.setToolTipText("Elija su impresora de tickets o \"Microsoft Print to PDF\" para guardarlo como PDF");
        Utils.Theme.button(print, Utils.Theme.ACCENT);
        Utils.Theme.secondary(close);
        print.setPreferredSize(new Dimension(110, 34));
        close.setPreferredSize(new Dimension(100, 34));
        print.addActionListener(e -> print());
        close.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        buttons.add(print);
        buttons.add(close);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(scroll, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(print);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        int prefH = Math.min((int) (renderer.getHeight() * SCALE) + 110, 760);
        setSize((int) (renderer.getWidth() * SCALE) + 80, Math.max(prefH, 400));
        setLocationRelativeTo(owner);
    }

    private static String title(Receipt r) {
        String t = r.getTitle().substring(0, 1) + r.getTitle().substring(1).toLowerCase();
        return r.getFolio() > 0 ? t + " " + String.format("%06d", r.getFolio()) : t;
    }

    /** Muestra el ticket; si no existe avisa al usuario. */
    public static void show(Window owner, Receipt receipt) {
        if (receipt == null || receipt.isEmpty()) {
            Dialogs.warning("No se encontro la informacion del documento.");
            return;
        }
        new ReceiptDialog(owner, receipt).setVisible(true);
    }

    private void print() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(title(receipt));
        if (!job.printDialog()) {
            return;
        }
        PageFormat pf = job.defaultPage();
        double paperWidth = pf.getPaper().getWidth();
        double ticketWidth = renderer.getWidth();
        if (paperWidth <= ticketWidth + 30) {
            // Impresora termica: papel continuo del ancho del ticket
            Paper p = new Paper();
            double h = renderer.getHeight();
            p.setSize(ticketWidth, h);
            p.setImageableArea(0, 0, ticketWidth, h);
            pf.setPaper(p);
            renderer.setOffsetX(0);
        } else {
            // Hoja carta/A4 (o PDF): ticket centrado en la parte superior
            renderer.setOffsetX(Math.max(0, (pf.getImageableWidth() - ticketWidth) / 2));
        }
        job.setPrintable(renderer, pf);
        try {
            job.print();
        } catch (PrinterException ex) {
            Dialogs.error("No se pudo imprimir: " + ex.getMessage());
        } finally {
            renderer.setOffsetX(0);
        }
    }
}
