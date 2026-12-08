package spacefarm;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

public class OrbitalClockPanel extends JPanel {
    private double orbitAngle  = 0;
    private boolean inSunlight = true;
    private double missionDays = 0;
    private static final double SUNLIT_DEG = 216; // 60% of 360

    public OrbitalClockPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(180, 190));
    }

    public void update(double angleDeg, boolean sunlit, double days) {
        this.orbitAngle  = angleDeg;
        this.inSunlight  = sunlit;
        this.missionDays = days;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        int r  = Math.max(20, Math.min(w / 2 - 20, (h - 50) / 2));
        int cx = w / 2, cy = 10 + r;

        // Earth shadow arc (eclipse zone)
        g2.setColor(new Color(0, 0, 0, 80));
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);

        // Sunlit arc
        g2.setColor(new Color(255, 220, 50, 60));
        g2.fillArc(cx - r, cy - r, r * 2, r * 2, 0, (int) SUNLIT_DEG);

        // Orbit ring
        g2.setColor(Theme.BORDER);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval(cx - r, cy - r, r * 2, r * 2);

        // Earth at center
        g2.setColor(new Color(30, 100, 200));
        int er = 16;
        g2.fillOval(cx - er, cy - er, er * 2, er * 2);
        g2.setColor(new Color(20, 150, 60));
        g2.fillArc(cx - er, cy - er, er * 2, er * 2, 30, 100);
        g2.fillArc(cx - er, cy - er, er * 2, er * 2, 180, 60);
        g2.setColor(Theme.BORDER);
        g2.drawOval(cx - er, cy - er, er * 2, er * 2);

        // Station dot
        double rad = Math.toRadians(orbitAngle - 90);
        int sx = (int)(cx + r * Math.cos(rad));
        int sy = (int)(cy + r * Math.sin(rad));
        Color stationColor = inSunlight ? Theme.ACCENT_YELLOW : Theme.ACCENT_BLUE;
        // Glow
        g2.setColor(new Color(stationColor.getRed(), stationColor.getGreen(), stationColor.getBlue(), 60));
        g2.fillOval(sx - 8, sy - 8, 16, 16);
        g2.setColor(stationColor);
        g2.fillOval(sx - 4, sy - 4, 8, 8);

        // Phase label
        g2.setFont(Theme.FONT_LABEL);
        g2.setColor(inSunlight ? Theme.ACCENT_YELLOW : Theme.ACCENT_BLUE);
        String phase = inSunlight ? "SUNLIT" : "ECLIPSE";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(phase, (w - fm.stringWidth(phase)) / 2, cy + r + 22);

        // Mission day
        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_SECONDARY);
        fm = g2.getFontMetrics();
        String dayStr = String.format("Day %.1f", missionDays);
        g2.drawString(dayStr, (w - fm.stringWidth(dayStr)) / 2, cy + r + 40);
    }
}
