package spacefarm;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * A vertical or horizontal resource gauge with label, value, and colour coding.
 */
public class GaugePanel extends JPanel {
    private double value = 1.0;  // 0-1
    private String label;
    private String unit;
    private boolean vertical;
    private Color barColor = Theme.ACCENT_GREEN;

    public GaugePanel(String label, String unit, boolean vertical) {
        this.label    = label;
        this.unit     = unit;
        this.vertical = vertical;
        setOpaque(false);
        if (vertical) setPreferredSize(new Dimension(70, 200));
        else          setPreferredSize(new Dimension(200, 40));
    }

    public void setValue(double v) {
        this.value    = Math.max(0, Math.min(1, v));
        this.barColor = Theme.statusColor(value);
        repaint();
    }

    public void setBarColor(Color c) { this.barColor = c; repaint(); }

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
        int barW = 24, barH = h - 50;
        int barX = (w - barW) / 2;
        int barY = 10;

        // Track
        g2.setColor(Theme.GAUGE_BG);
        g2.fillRoundRect(barX, barY, barW, barH, 6, 6);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(barX, barY, barW, barH, 6, 6);

        // Fill
        int fillH = (int) (barH * value);
        int fillY = barY + barH - fillH;
        GradientPaint gp = new GradientPaint(barX, fillY, barColor.brighter(), barX, barY + barH, barColor.darker());
        g2.setPaint(gp);
        g2.fillRoundRect(barX, fillY, barW, fillH, 6, 6);

        // Glow if critical
        if (value < 0.25) {
            g2.setColor(new Color(255, 60, 60, 50));
            g2.fillRoundRect(barX - 3, barY, barW + 6, barH, 8, 8);
        }

        // Label
        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_SECONDARY);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(label, (w - fm.stringWidth(label)) / 2, h - 22);

        // Value
        String valStr = String.format("%.0f%%", value * 100);
        g2.setFont(Theme.FONT_BODY);
        g2.setColor(barColor);
        g2.drawString(valStr, (w - fm.stringWidth(valStr)) / 2, h - 6);
    }

    private void paintHorizontal(Graphics2D g2, int w, int h) {
        int trackH = 14, trackY = (h - trackH) / 2 - 5;
        int labelH  = trackY - 2;

        // Label
        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_SECONDARY);
        g2.drawString(label, 0, labelH + 2);

        // Value text
        String valStr = String.format("%.0f%s", value * 100, unit);
        FontMetrics fm = g2.getFontMetrics(Theme.FONT_SMALL);
        g2.setColor(barColor);
        g2.drawString(valStr, w - fm.stringWidth(valStr), labelH + 2);

        // Track
        g2.setColor(Theme.GAUGE_BG);
        g2.fillRoundRect(0, trackY, w, trackH, 4, 4);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, trackY, w, trackH, 4, 4);

        // Fill
        int fillW = (int)(w * value);
        GradientPaint gp = new GradientPaint(0, trackY, barColor.darker(), fillW, trackY, barColor.brighter());
        g2.setPaint(gp);
        if (fillW > 4) g2.fillRoundRect(0, trackY, fillW, trackH, 4, 4);
    }
}
