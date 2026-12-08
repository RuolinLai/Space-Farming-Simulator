package spacefarm;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Top-down view of the orbit. The Sun is to the right, so Earth's shadow points
 * left. The station moves counter-clockwise.
 *
 * Engine angle θ: 0–216° sunlit, 216–360° eclipse (60% / 40%).
 * The eclipse part is drawn centred on the anti-Sun direction (screen angle 180°),
 * so screen angle φ = θ − 108°. With this one mapping used for both the station
 * and the shadow, the picture always agrees with the SUNLIT / ECLIPSE label.
 */
public class OrbitalClockPanel extends JPanel {
    private static final double ECLIPSE_START = 216;               // θ where the shadow begins
    private static final double ECLIPSE_SPAN  = 360 - ECLIPSE_START; // 144°
    private static final double OFFSET = ECLIPSE_START + ECLIPSE_SPAN / 2 - 180; // 108°

    private double orbitAngle  = 0;
    private boolean inSunlight = true;
    private double missionDays = 0;

    public OrbitalClockPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(220, 200));
    }

    public void update(double angleDeg, boolean sunlit, double days) {
        this.orbitAngle  = angleDeg;
        this.inSunlight  = sunlit;
        this.missionDays = days;
        repaint();
    }

    /** Screen angle in degrees, counter-clockwise from 3 o'clock (same convention as Arc2D). */
    private static double screenAngle(double engineAngle) {
        return engineAngle - OFFSET;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        int r  = Math.max(24, Math.min(w / 2 - 42, (h - 52) / 2));
        int cx = w / 2, cy = 8 + r;
        Rectangle2D box = new Rectangle2D.Double(cx - r, cy - r, 2 * r, 2 * r);

        double eclipseStartPhi = screenAngle(ECLIPSE_START);   // 108°

        // Earth's shadow: everything on the far side from the Sun
        g2.setColor(new Color(0, 0, 0, 110));
        g2.fill(new Arc2D.Double(box, eclipseStartPhi, ECLIPSE_SPAN, Arc2D.PIE));

        // Sunlit side of the orbit
        g2.setColor(new Color(255, 220, 50, 38));
        g2.fill(new Arc2D.Double(box, eclipseStartPhi + ECLIPSE_SPAN, 360 - ECLIPSE_SPAN, Arc2D.PIE));

        // Orbit ring: yellow where sunlit, blue where in shadow
        g2.setStroke(new BasicStroke(2.5f));
        g2.setColor(Theme.alpha(Theme.ACCENT_YELLOW, 200));
        g2.draw(new Arc2D.Double(box, eclipseStartPhi + ECLIPSE_SPAN, 360 - ECLIPSE_SPAN, Arc2D.OPEN));
        g2.setColor(Theme.alpha(Theme.ACCENT_BLUE, 200));
        g2.draw(new Arc2D.Double(box, eclipseStartPhi, ECLIPSE_SPAN, Arc2D.OPEN));

        // Sun, off to the right, with rays pointing at Earth
        int sunX = cx + r + 24, sunY = cy;
        g2.setColor(Theme.alpha(Theme.ACCENT_YELLOW, 70));
        g2.fillOval(sunX - 14, sunY - 14, 28, 28);
        g2.setColor(Theme.ACCENT_YELLOW);
        g2.fillOval(sunX - 8, sunY - 8, 16, 16);
        g2.setFont(Theme.FONT_LABEL);
        FontMetrics fl = g2.getFontMetrics();
        g2.drawString("SUN", sunX - fl.stringWidth("SUN") / 2, sunY + 28);

        // Earth: day side faces the Sun, night side is darker
        int er = Math.max(12, r / 4);
        Ellipse2D earth = new Ellipse2D.Double(cx - er, cy - er, 2 * er, 2 * er);
        g2.setColor(new Color(30, 100, 200));
        g2.fill(earth);
        g2.setColor(new Color(20, 150, 60));
        g2.fillArc(cx - er, cy - er, 2 * er, 2 * er, 30, 100);
        g2.fillArc(cx - er, cy - er, 2 * er, 2 * er, 200, 60);
        g2.setColor(new Color(0, 0, 0, 120));
        g2.fill(new Arc2D.Double(cx - er, cy - er, 2 * er, 2 * er, 90, 180, Arc2D.CHORD));
        g2.setColor(Theme.BORDER);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(earth);

        // Station
        double phi = Math.toRadians(screenAngle(orbitAngle));
        int sx = (int) Math.round(cx + r * Math.cos(phi));
        int sy = (int) Math.round(cy - r * Math.sin(phi));
        Color stationColor = inSunlight ? Theme.ACCENT_YELLOW : Theme.ACCENT_BLUE;
        g2.setColor(Theme.alpha(stationColor, 70));
        g2.fillOval(sx - 9, sy - 9, 18, 18);
        g2.setColor(stationColor);
        g2.fillOval(sx - 5, sy - 5, 10, 10);
        g2.setColor(Theme.BG_DARK);
        g2.drawOval(sx - 5, sy - 5, 10, 10);

        // Phase + day labels
        g2.setColor(stationColor);
        String phase = inSunlight ? "SUNLIT" : "ECLIPSE (Earth's shadow)";
        g2.drawString(phase, (w - fl.stringWidth(phase)) / 2, cy + r + 22);

        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_SECONDARY);
        FontMetrics fm = g2.getFontMetrics();
        String dayStr = String.format("Day %.1f", missionDays);
        g2.drawString(dayStr, (w - fm.stringWidth(dayStr)) / 2, cy + r + 40);
        g2.dispose();
    }
}
