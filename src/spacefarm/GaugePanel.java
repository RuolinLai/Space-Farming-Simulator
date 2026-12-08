package spacefarm;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.function.DoubleFunction;

/**
 * A vertical or horizontal resource gauge with label, value, and colour coding.
 */
public class GaugePanel extends JPanel {
    private double value = 1.0;  // 0-1
    private String label;
    private String unit;
    private boolean vertical;
    private Color barColor = Theme.ACCENT_GREEN;
    private DoubleFunction<String> formatter;

    public GaugePanel(String label, String unit, boolean vertical) {
        this.label    = label;
        this.unit     = unit;
        this.vertical = vertical;
        setOpaque(false);
        if (vertical) setPreferredSize(new Dimension(70, 210));
        else          setPreferredSize(new Dimension(200, 40));
    }

    public void setValue(double v) {
        this.value    = Math.max(0, Math.min(1, v));
        this.barColor = Theme.statusColor(value);
        repaint();
    }

    public void setBarColor(Color c) { this.barColor = c; repaint(); }

    /** Show the value in real units (e.g. "170 L") instead of a percentage. */
    public void setFormatter(DoubleFunction<String> f) { this.formatter = f; repaint(); }

    private String valueText() {
        return formatter != null ? formatter.apply(value) : String.format("%.0f%s", value * 100, unit);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        if (vertical) paintVertical(g2, w, h);
        else          paintHorizontal(g2, w, h);
    }

    private void paintVertical(Graphics2D g2, int w, int h) {
        int barW = 28, barH = h - 56;
        int barX = (w - barW) / 2;
        int barY = 8;

        // Track
        g2.setColor(Theme.GAUGE_BG);
        g2.fillRoundRect(barX, barY, barW, barH, 10, 10);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(barX, barY, barW, barH, 10, 10);

        // Fill
        int fillH = (int) (barH * value);
        int fillY = barY + barH - fillH;
        g2.setPaint(new GradientPaint(barX, fillY, barColor.brighter(), barX, barY + barH, barColor.darker()));
        g2.fillRoundRect(barX + 2, fillY + 2, barW - 4, Math.max(0, fillH - 4), 8, 8);

        // Glow if critical
        if (value < 0.25) {
            g2.setColor(Theme.alpha(Theme.ACCENT_RED, 60));
            g2.fillRoundRect(barX - 3, barY - 3, barW + 6, barH + 6, 12, 12);
        }

        // Value
        String valStr = valueText();
        g2.setFont(Theme.FONT_VALUE);
        g2.setColor(barColor);
        FontMetrics fv = g2.getFontMetrics();
        g2.drawString(valStr, (w - fv.stringWidth(valStr)) / 2, barY + barH + 22);

        // Label
        g2.setFont(Theme.FONT_LABEL);
        g2.setColor(Theme.TEXT_SECONDARY);
        FontMetrics fl = g2.getFontMetrics();
        g2.drawString(label, (w - fl.stringWidth(label)) / 2, barY + barH + 42);
    }

    private void paintHorizontal(Graphics2D g2, int w, int h) {
        // Caption row
        g2.setFont(Theme.FONT_LABEL);
        FontMetrics fl = g2.getFontMetrics();
        int textY = fl.getAscent();
        g2.setColor(Theme.TEXT_SECONDARY);
        g2.drawString(label, 0, textY);

        String valStr = valueText();
        g2.setFont(Theme.FONT_VALUE);
        FontMetrics fv = g2.getFontMetrics();
        g2.setColor(barColor);
        g2.drawString(valStr, w - fv.stringWidth(valStr) - 1, textY);

        // Track below the caption
        int trackH = 10, trackY = textY + 8;
        g2.setColor(Theme.GAUGE_BG);
        g2.fillRoundRect(0, trackY, w - 1, trackH, trackH, trackH);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, trackY, w - 1, trackH, trackH, trackH);

        int fillW = (int) ((w - 1) * value);
        if (fillW > 4) {
            g2.setPaint(new GradientPaint(0, trackY, barColor.darker(), fillW, trackY, barColor.brighter()));
            g2.fillRoundRect(0, trackY, fillW, trackH, trackH, trackH);
        }
    }
}
