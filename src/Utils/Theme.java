package Utils;

import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.InsetsUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;

/**
 * Paleta de colores y apariencia plana de toda la aplicacion.
 * Para cambiar el color principal edite ACCENT en Models.AppInfo.
 */
public final class Theme {

    public static final Color ACCENT = Models.AppInfo.ACCENT;
    public static final Color ACCENT_DARK = Models.AppInfo.ACCENT_DARK;
    public static final Color SIDEBAR = Models.AppInfo.SIDEBAR;
    public static final Color SIDEBAR_HOVER = Models.AppInfo.SIDEBAR_HOVER;
    public static final Color BG = new Color(243, 244, 246);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(17, 24, 39);
    public static final Color MUTED = new Color(107, 114, 128);
    public static final Color BORDER = new Color(209, 213, 219);
    public static final Color STRIPE = new Color(249, 250, 251);
    public static final Color SELECTION = new Color(219, 234, 254);
    public static final Color HEADER_TABLE = new Color(55, 65, 81);
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color ROW_DANGER = new Color(254, 226, 226);
    public static final Color ROW_WARNING = new Color(254, 243, 199);
    public static final Color ROW_SUCCESS = new Color(220, 252, 231);

    private Theme() {
    }

    public static Font font(int size, int style) {
        return new Font("Segoe UI", style, size);
    }

    /** Aplica la apariencia plana (Metal sin degradados) y los colores globales. */
    public static void apply() {
        try {
            MetalLookAndFeel.setCurrentTheme(new DefaultMetalTheme() {
                @Override
                public FontUIResource getControlTextFont() {
                    return new FontUIResource(font(13, Font.PLAIN));
                }

                @Override
                public FontUIResource getUserTextFont() {
                    return new FontUIResource(font(13, Font.PLAIN));
                }

                @Override
                public FontUIResource getMenuTextFont() {
                    return new FontUIResource(font(13, Font.PLAIN));
                }

                @Override
                public FontUIResource getSystemTextFont() {
                    return new FontUIResource(font(13, Font.PLAIN));
                }

                @Override
                public FontUIResource getWindowTitleFont() {
                    return new FontUIResource(font(13, Font.BOLD));
                }
            });
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception e) {
            // se conserva el aspecto por defecto
        }
        Border field = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(4, 8, 4, 8));
        UIManager.put("Button.gradient", null);
        UIManager.put("ToggleButton.gradient", null);
        UIManager.put("Button.select", new ColorUIResource(ACCENT_DARK));
        UIManager.put("Button.focus", new ColorUIResource(new Color(0, 0, 0, 0)));
        UIManager.put("Button.margin", new InsetsUIResource(4, 12, 4, 12));
        UIManager.put("TextField.border", field);
        UIManager.put("PasswordField.border", field);
        UIManager.put("TextArea.border", field);
        UIManager.put("TextField.selectionBackground", new ColorUIResource(SELECTION));
        UIManager.put("ComboBox.background", new ColorUIResource(Color.WHITE));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(SELECTION));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("ComboBox.buttonBackground", new ColorUIResource(Color.WHITE));
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDER));
        UIManager.put("OptionPane.messageFont", new FontUIResource(font(14, Font.PLAIN)));
        UIManager.put("OptionPane.buttonFont", new FontUIResource(font(13, Font.BOLD)));
        UIManager.put("Panel.background", new ColorUIResource(BG));
        UIManager.put("OptionPane.background", new ColorUIResource(BG));
        UIManager.put("ToolTip.background", new ColorUIResource(new Color(31, 41, 55)));
        UIManager.put("ToolTip.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(4, 8, 4, 8));
        UIManager.put("TabbedPane.contentAreaColor", new ColorUIResource(BG));
        UIManager.put("CheckBox.background", new ColorUIResource(CARD));
    }

    /** Boton plano con color de fondo. */
    public static void button(JButton b, Color bg) {
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(true);
        b.setOpaque(true);
        b.setMargin(new Insets(4, 12, 4, 12));
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    /** Boton secundario: blanco con borde gris. */
    public static void secondary(JButton b) {
        b.setBackground(Color.WHITE);
        b.setForeground(TEXT);
        b.setFocusPainted(false);
        b.setBorderPainted(true);
        b.setBorder(BorderFactory.createLineBorder(BORDER));
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }
}
