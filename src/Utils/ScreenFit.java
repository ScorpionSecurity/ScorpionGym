package Utils;

import java.awt.Container;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Si la pantalla es mas chica que la ventana (por ejemplo laptops de
 * 1366x768), reduce la ventana y agrega barra de desplazamiento al contenido.
 */
public final class ScreenFit {

    private ScreenFit() {
    }

    public static void fit(JFrame frame, JPanel content) {
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int excessH = frame.getHeight() - usable.height;
        int excessW = frame.getWidth() - usable.width;
        if (excessH <= 0 && excessW <= 0) {
            return;
        }
        excessH = Math.max(0, excessH);
        excessW = Math.max(0, excessW);
        Container cp = frame.getContentPane();
        Rectangle b = content.getBounds();
        cp.remove(content);
        content.setPreferredSize(new Dimension(b.width, b.height));
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getHorizontalScrollBar().setUnitIncrement(18);
        if (excessW == 0) {
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        }
        cp.add(scroll, new org.netbeans.lib.awtextra.AbsoluteConstraints(b.x, b.y, b.width - excessW, b.height - excessH));
        frame.setSize(frame.getWidth() - excessW, frame.getHeight() - excessH);
        cp.revalidate();
    }
}
