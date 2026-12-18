package Views;

import Models.LineItem;
import Models.Receipt;
import Utils.Money;
import Utils.NumberToWords;
import Utils.Settings;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ImageIcon;

/**
 * Dibuja tickets, recibos, comprobantes y cortes de caja. Se usa tanto para la
 * vista previa en pantalla como para imprimir (impresora termica de 58/80 mm
 * o impresora normal / "Microsoft Print to PDF").
 */
public class ReceiptRenderer implements Printable {

    public static final double POINTS_PER_MM = 72.0 / 25.4;
    private static final int MARGIN = 8;

    private final Receipt receipt;
    private final double width;
    private final Image logo;

    private final Font fTitle = new Font("SansSerif", Font.BOLD, 11);
    private final Font fBold = new Font("SansSerif", Font.BOLD, 8);
    private final Font fText = new Font("SansSerif", Font.PLAIN, 8);
    private final Font fSmall = new Font("SansSerif", Font.PLAIN, 7);
    private final Font fTotal = new Font("SansSerif", Font.BOLD, 12);

    /** Desplazamiento horizontal al imprimir en hoja carta (para centrar el ticket). */
    private double offsetX = 0;

    public ReceiptRenderer(Receipt receipt) {
        this.receipt = receipt;
        this.width = Settings.paperMm() * POINTS_PER_MM;
        Image img = null;
        java.net.URL url = getClass().getResource("/Images/logo_ticket.png");
        if (url != null) {
            img = new ImageIcon(url).getImage();
        }
        this.logo = img;
    }

    public double getWidth() {
        return width;
    }

    public void setOffsetX(double offsetX) {
        this.offsetX = offsetX;
    }

    /** Alto total del ticket en puntos. */
    public double getHeight() {
        java.awt.image.BufferedImage tmp = new java.awt.image.BufferedImage(1, 1,
                java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g = tmp.createGraphics();
        double h = paint(g, false);
        g.dispose();
        return h;
    }

    /**
     * Dibuja (o solo mide si draw = false) el ticket desde y = 0.
     *
     * @return alto ocupado en puntos
     */
    public double paint(Graphics2D g, boolean draw) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);
        Cursor c = new Cursor(g, draw);

        // Encabezado del negocio
        if (logo != null && logo.getWidth(null) > 0) {
            int h = 40;
            int w = (int) Math.round(logo.getWidth(null) * (h / (double) logo.getHeight(null)));
            if (draw) {
                g.drawImage(logo, (int) Math.round((width - w) / 2), (int) c.y, w, h, null);
            }
            c.y += h + 4;
        }
        c.centerWrapped(Settings.businessName().toUpperCase(), fTitle);
        if (!Settings.address().isEmpty()) {
            c.centerWrapped(Settings.address(), fSmall);
        }
        if (!Settings.phone().isEmpty()) {
            c.center("Tel. " + Settings.phone(), fSmall);
        }
        if (!Settings.rfc().isEmpty()) {
            c.center("RFC: " + Settings.rfc(), fSmall);
        }
        c.gap(3);
        c.rule(true);
        c.center(receipt.getTitle(), fBold);
        if (receipt.getStatus() != null && !receipt.getStatus().isEmpty()) {
            c.center("*** " + receipt.getStatus().toUpperCase() + " ***", fBold);
        }
        c.rule(true);

        // Datos de la operacion
        if (receipt.getFolio() > 0) {
            c.pair("Folio:", String.format("%06d", receipt.getFolio()), fText, fBold);
        }
        c.pair("Fecha:", nullSafe(receipt.getDate()), fText, fText);
        if (receipt.getEmployee() != null) {
            c.pair(receipt.getEmployeeLabel(), receipt.getEmployee(), fText, fText);
        }
        if (receipt.getPartyLabel() != null) {
            c.leftWrapped(receipt.getPartyLabel() + " " + nullSafe(receipt.getPartyName()), fText);
        }
        for (String[] p : receipt.getInfo()) {
            c.pair(p[0], p[1], fText, fText);
        }

        // Renglones
        if (!receipt.getItems().isEmpty()) {
            c.rule(false);
            c.columns("CANT  DESCRIPCION", "IMPORTE", fBold);
            c.rule(false);
            for (LineItem item : receipt.getItems()) {
                c.leftWrapped(item.getProductName(), fText);
                c.columns("  " + item.getQuantity() + " x $" + Money.format(item.getPrice()),
                        "$" + Money.format(item.getSubtotal()), fText);
            }
            c.rule(false);
            c.pair("Artículos:", String.valueOf(receipt.getTotalUnits()), fText, fText);
        } else {
            c.rule(false);
        }
        for (String[] p : receipt.getSummary()) {
            c.pair(p[0], p[1], fText, fText);
        }

        // Totales
        BigDecimal total = receipt.getTotal();
        BigDecimal rate = Settings.ivaRate();
        if (receipt.isShowTax() && rate.signum() > 0 && !receipt.getItems().isEmpty()) {
            BigDecimal divisor = BigDecimal.ONE.add(rate.movePointLeft(2));
            BigDecimal subtotal = total.divide(divisor, 2, RoundingMode.HALF_UP);
            c.pair("Subtotal:", "$" + Money.format(subtotal), fText, fText);
            c.pair("IVA " + rate.stripTrailingZeros().toPlainString() + "%:",
                    "$" + Money.format(total.subtract(subtotal)), fText, fText);
        }
        c.gap(2);
        c.pair(receipt.getTotalLabel(), "$" + Money.format(total), fTotal, fTotal);
        c.centerWrapped("(" + NumberToWords.pesos(total) + ")", fSmall);

        if (receipt.getPaymentMethod() != null) {
            c.gap(3);
            c.pair("Forma de pago:", receipt.getPaymentMethod(), fText, fText);
            if (receipt.getAmountPaid() != null) {
                c.pair("Recibido:", "$" + Money.format(receipt.getAmountPaid()), fText, fText);
            }
            if (receipt.getChange() != null) {
                c.pair("Cambio:", "$" + Money.format(receipt.getChange()), fBold, fBold);
            }
        }
        c.rule(true);
        if (receipt.isSignature()) {
            c.gap(18);
            c.center("_____________________________", fText);
            c.center("Nombre y firma", fSmall);
        } else {
            c.centerWrapped(Settings.footer(), fBold);
            c.center("Conserve este ticket para cualquier aclaración", fSmall);
        }
        c.gap(6);
        return c.y;
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }

    @Override
    public int print(Graphics graphics, PageFormat pf, int pageIndex) {
        double total = getHeight();
        double pageHeight = pf.getImageableHeight();
        int pages = (int) Math.ceil(total / pageHeight);
        if (pageIndex >= pages) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(pf.getImageableX() + offsetX, pf.getImageableY() - pageIndex * pageHeight);
        g.setClip(0, (int) (pageIndex * pageHeight), (int) Math.ceil(width), (int) Math.ceil(pageHeight));
        paint(g, true);
        g.dispose();
        return PAGE_EXISTS;
    }

    /** Posicion vertical y utilidades de dibujo. */
    private final class Cursor {

        private final Graphics2D g;
        private final boolean draw;
        double y = MARGIN / 2.0;

        Cursor(Graphics2D g, boolean draw) {
            this.g = g;
            this.draw = draw;
        }

        private FontMetrics fm(Font f) {
            return g.getFontMetrics(f);
        }

        void gap(double h) {
            y += h;
        }

        void center(String text, Font f) {
            FontMetrics m = fm(f);
            y += m.getAscent();
            if (draw) {
                g.setFont(f);
                g.drawString(text, (float) ((width - m.stringWidth(text)) / 2), (float) y);
            }
            y += m.getDescent() + 1;
        }

        void centerWrapped(String text, Font f) {
            for (String line : wrap(text, f, width - 2 * MARGIN)) {
                center(line, f);
            }
        }

        void leftWrapped(String text, Font f) {
            for (String line : wrap(text, f, width - 2 * MARGIN)) {
                FontMetrics m = fm(f);
                y += m.getAscent();
                if (draw) {
                    g.setFont(f);
                    g.drawString(line, MARGIN, (float) y);
                }
                y += m.getDescent() + 1;
            }
        }

        void columns(String left, String right, Font f) {
            pair(left, right, f, f);
        }

        void pair(String left, String right, Font fLeft, Font fRight) {
            FontMetrics ml = fm(fLeft);
            FontMetrics mr = fm(fRight);
            y += Math.max(ml.getAscent(), mr.getAscent());
            if (draw) {
                g.setFont(fLeft);
                g.drawString(left, MARGIN, (float) y);
                g.setFont(fRight);
                g.drawString(right, (float) (width - MARGIN - mr.stringWidth(right)), (float) y);
            }
            y += Math.max(ml.getDescent(), mr.getDescent()) + 1;
        }

        void rule(boolean solid) {
            y += 3;
            if (draw) {
                g.setStroke(solid ? new BasicStroke(0.8f)
                        : new BasicStroke(0.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                                new float[]{2f, 2f}, 0f));
                g.drawLine(MARGIN, (int) y, (int) (width - MARGIN), (int) y);
            }
            y += 4;
        }

        private List<String> wrap(String text, Font f, double max) {
            List<String> lines = new ArrayList<>();
            FontMetrics m = fm(f);
            StringBuilder line = new StringBuilder();
            for (String word : text.split("\\s+")) {
                String candidate = line.length() == 0 ? word : line + " " + word;
                if (m.stringWidth(candidate) <= max || line.length() == 0) {
                    line.setLength(0);
                    line.append(candidate);
                } else {
                    lines.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                }
            }
            if (line.length() > 0) {
                lines.add(line.toString());
            }
            return lines;
        }
    }
}
