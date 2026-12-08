package spacefarm;

import java.awt.*;

public class Theme {
    // Dark space palette
    public static final Color BG_DARK       = new Color(9,  13, 26);
    public static final Color BG_PANEL      = new Color(17, 25, 46);
    public static final Color BG_CARD       = new Color(26, 38, 66);
    public static final Color BG_HOVER      = new Color(36, 52, 88);
    public static final Color ACCENT_BLUE   = new Color(64, 190, 255);
    public static final Color ACCENT_GREEN  = new Color(40, 225, 145);
    public static final Color ACCENT_ORANGE = new Color(255, 170, 60);
    public static final Color ACCENT_RED    = new Color(255, 90,  90);
    public static final Color ACCENT_YELLOW = new Color(255, 215, 80);
    public static final Color ACCENT_PURPLE = new Color(185, 140, 255);
    public static final Color TEXT_PRIMARY   = new Color(232, 240, 255);
    public static final Color TEXT_SECONDARY = new Color(160, 182, 215);
    public static final Color TEXT_MUTED     = new Color(115, 135, 170);
    public static final Color BORDER         = new Color(42,  62, 104);
    public static final Color GAUGE_BG       = new Color(12,  18, 36);

    private static final String UI   = pick("Segoe UI", "Microsoft YaHei UI", "Dialog");
    private static final String MONO = pick("Consolas", "Menlo", "Monospaced");

    public static final Font FONT_TITLE  = new Font(UI,   Font.BOLD,  24);
    public static final Font FONT_HEADER = new Font(UI,   Font.BOLD,  15);
    public static final Font FONT_BODY   = new Font(UI,   Font.PLAIN, 14);
    public static final Font FONT_SMALL  = new Font(UI,   Font.PLAIN, 13);
    public static final Font FONT_LABEL  = new Font(UI,   Font.BOLD,  12);   // gauge captions
    public static final Font FONT_MONO   = new Font(MONO, Font.PLAIN, 13);
    public static final Font FONT_VALUE  = new Font(MONO, Font.BOLD,  14);   // numeric readouts

    private static String pick(String... names) {
        java.util.Set<String> avail = java.util.Set.of(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String n : names) if (avail.contains(n)) return n;
        return names[names.length - 1];
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    public static Color statusColor(double pct) {
        if (pct > 0.6) return ACCENT_GREEN;
        if (pct > 0.3) return ACCENT_YELLOW;
        return ACCENT_RED;
    }

    public static Color alertColor(AlertSystem.AlertLevel level) {
        return switch (level) {
            case GREEN  -> ACCENT_GREEN;
            case YELLOW -> ACCENT_YELLOW;
            case RED    -> ACCENT_RED;
        };
    }
}
