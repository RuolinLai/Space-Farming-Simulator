package spacefarm;

import java.awt.*;

public class Theme {
    // Dark space palette
    public static final Color BG_DARK       = new Color(8,  12, 24);
    public static final Color BG_PANEL      = new Color(14, 20, 38);
    public static final Color BG_CARD       = new Color(20, 30, 55);
    public static final Color ACCENT_BLUE   = new Color(0,  170, 255);
    public static final Color ACCENT_GREEN  = new Color(0,  220, 130);
    public static final Color ACCENT_ORANGE = new Color(255, 160, 30);
    public static final Color ACCENT_RED    = new Color(255, 70,  70);
    public static final Color ACCENT_YELLOW = new Color(255, 220, 50);
    public static final Color ACCENT_PURPLE = new Color(170, 100, 255);
    public static final Color TEXT_PRIMARY   = new Color(220, 235, 255);
    public static final Color TEXT_SECONDARY = new Color(120, 150, 190);
    public static final Color BORDER         = new Color(30,  50,  90);
    public static final Color GAUGE_BG       = new Color(15,  22,  42);

    public static final Font FONT_TITLE  = new Font("Consolas", Font.BOLD,  20);
    public static final Font FONT_HEADER = new Font("Consolas", Font.BOLD,  14);
    public static final Font FONT_BODY   = new Font("Consolas", Font.PLAIN, 12);
    public static final Font FONT_SMALL  = new Font("Consolas", Font.PLAIN, 11);
    public static final Font FONT_MONO   = new Font("Consolas", Font.PLAIN, 13);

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
