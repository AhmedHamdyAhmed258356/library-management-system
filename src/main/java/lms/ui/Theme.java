package lms.ui;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Colours, fonts and the global look of the application. */
public final class Theme {

    public static final Color NAVY       = new Color(0x14263A);
    public static final Color NAVY_SOFT  = new Color(0x1E3550);
    public static final Color ACCENT     = new Color(0x2F6FA8);
    public static final Color ACCENT_DRK = new Color(0x255C8C);
    public static final Color GOLD       = new Color(0xC8A24A);
    public static final Color BG         = new Color(0xF2F4F7);
    public static final Color CARD       = Color.WHITE;
    public static final Color INK        = new Color(0x1B2430);
    public static final Color MUTED      = new Color(0x64717F);
    public static final Color LINE       = new Color(0xDDE3EA);
    public static final Color STRIPE     = new Color(0xF8FAFC);
    public static final Color OK         = new Color(0x1F7A4D);
    public static final Color DANGER     = new Color(0xB03A33);
    public static final Color HEADER_BG  = new Color(0xEDF1F6);

    public static final String FAMILY = pickFamily();

    private Theme() { }

    public static Font font(int style, int size) {
        return new Font(FAMILY, style, size);
    }

    public static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // The cross-platform look and feel stays in place; the custom painting still applies.
        }
        UIManager.put("control", CARD);
        UIManager.put("info", CARD);
        UIManager.put("nimbusBase", ACCENT_DRK);
        UIManager.put("nimbusBlueGrey", LINE);
        UIManager.put("nimbusLightBackground", CARD);
        UIManager.put("text", INK);
        UIManager.put("Label.font", font(Font.PLAIN, 13));
        UIManager.put("Button.font", font(Font.PLAIN, 13));
        UIManager.put("TextField.font", font(Font.PLAIN, 13));
        UIManager.put("PasswordField.font", font(Font.PLAIN, 13));
        UIManager.put("ComboBox.font", font(Font.PLAIN, 13));
        UIManager.put("Table.font", font(Font.PLAIN, 13));
        UIManager.put("TableHeader.font", font(Font.BOLD, 12));
        UIManager.put("TabbedPane.font", font(Font.PLAIN, 13));
        UIManager.put("OptionPane.font", font(Font.PLAIN, 13));
        UIManager.put("ToolTip.font", font(Font.PLAIN, 12));
        UIManager.put("Table.showGrid", Boolean.FALSE);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 0));
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
    }

    private static String pickFamily() {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String[] preferred = {"Noto Sans", "Segoe UI", "DejaVu Sans", "Liberation Sans", "Cantarell"};
        for (String family : preferred) {
            if (available.contains(family)) {
                return family;
            }
        }
        return Font.SANS_SERIF;
    }
}
