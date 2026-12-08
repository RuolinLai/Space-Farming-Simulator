package spacefarm;

import java.awt.*;
import javax.swing.*;

public class CropVisualPanel extends JPanel {
    private double growth  = 0;
    private double health  = 1;
    private double light   = 1;
    private CropType cropType = CropType.LETTUCE;
    private int harvests   = 0;
    private boolean alive = true;

    public CropVisualPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(200, 180));
    }

    public void update(double growth, double health, double light, CropType type, int harvests , boolean alive) {
        this.growth   = growth;
        this.health   = health;
        this.light    = light;
        this.cropType = type;
        this.harvests = harvests;
        this.alive = alive;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        // Module background
        g2.setColor(Theme.BG_CARD);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
        g2.setColor(Theme.BORDER);
        g2.setStroke(new BasicStroke(1));
        g2.drawRoundRect(0, 0, w - 1, h - 1, 10, 10);
// DEAD STATE overlay
        if (!alive) {
            g2.setColor(new Color(80, 0, 0, 60));
            g2.fillRoundRect(0, 0, w, h, 10, 10);

            // Draw wilted/brown plants
            int trayY2 = h - 55, trayW2 = (int)(w * 0.85), trayX2 = (w - trayW2) / 2;
            g2.setColor(new Color(30, 50, 80));
            g2.fillRoundRect(trayX2, trayY2, trayW2, 18, 6, 6);
            g2.setColor(new Color(80, 55, 20)); // dry tray
            g2.fillRoundRect(trayX2+2, trayY2+4, trayW2-4, 8, 3, 3);

            int numPlants = 5;
            for (int i = 0; i < numPlants; i++) {
                int px = trayX2 + 10 + i * (trayW2 - 20) / (numPlants - 1);
                g2.setColor(new Color(80, 60, 30));
                g2.setStroke(new BasicStroke(2));
                // Wilted stem — drooping
                g2.drawLine(px, trayY2, px + 5, trayY2 - 12);
                g2.drawLine(px + 5, trayY2 - 12, px + 8, trayY2 - 8);
            }

            // "DEAD" banner
            g2.setFont(new Font("Consolas", Font.BOLD, 16));
            g2.setColor(Theme.ACCENT_RED);
            String dead1 = "!! CROP DEAD !!";
            FontMetrics fm2 = g2.getFontMetrics();
            g2.drawString(dead1, (w - fm2.stringWidth(dead1)) / 2, h / 2 - 8);
            g2.setFont(Theme.FONT_SMALL);
            g2.setColor(Theme.TEXT_SECONDARY);


            // Bottom info
            g2.setFont(Theme.FONT_SMALL);
            g2.setColor(Theme.ACCENT_RED);
            g2.drawString(cropType.displayName + " [DEAD]", 10, h - 8);
            return;
        }


        // Hydroponic tray
        int trayY = h - 55, trayH = 18, trayW = (int)(w * 0.85);
        int trayX = (w - trayW) / 2;
        g2.setColor(new Color(30, 50, 80));
        g2.fillRoundRect(trayX, trayY, trayW, trayH, 6, 6);
        g2.setColor(Theme.ACCENT_BLUE.darker().darker());
        g2.fillRoundRect(trayX + 2, trayY + 4, trayW - 4, 8, 3, 3); // nutrient solution

        // Plant stems / leaves based on growth
        int numPlants = 5;
        Color leafColor = healthyGreen(health);
        for (int i = 0; i < numPlants; i++) {
            int px = trayX + 10 + i * (trayW - 20) / (numPlants - 1);
            int stemH = (int)(growth * 45) + 5;
            int py = trayY;

            // Stem
            g2.setColor(new Color(40, 120, 50));
            g2.setStroke(new BasicStroke(2));
            g2.drawLine(px, py, px, py - stemH);

            // Leaves (size grows with growth)
            int leafSize = (int)(growth * 14) + 3;
            g2.setColor(leafColor);
            if (growth > 0.1) {
                g2.fillOval(px - leafSize, py - stemH * 2 / 3 - leafSize / 2, leafSize, leafSize);
                g2.fillOval(px, py - stemH * 2 / 3 - leafSize / 2, leafSize, leafSize);
            }
            if (growth > 0.5) {
                g2.fillOval(px - leafSize * 3 / 2, py - stemH - leafSize / 2, (int)(leafSize * 1.3), (int)(leafSize * 1.3));
                g2.fillOval(px + leafSize / 4, py - stemH - leafSize / 2, (int)(leafSize * 1.3), (int)(leafSize * 1.3));
            }
            if (growth > 0.9) {
                // Fruit/head indicator
                g2.setColor(Theme.ACCENT_GREEN.brighter());
                g2.fillOval(px - 5, py - stemH - 10, 10, 10);
            }
        }

        // Growth progress bar at bottom
        g2.setFont(Theme.FONT_LABEL);
        g2.setColor(Theme.TEXT_PRIMARY);
        g2.drawString(cropType.displayName, 10, h - 8);
        g2.setFont(Theme.FONT_VALUE);

        String hStr = "×" + harvests;
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(Theme.ACCENT_YELLOW);
        g2.drawString(hStr, w - fm.stringWidth(hStr) - 10, h - 8);

        // Growth bar
        int barY = h - 22, barW = (int)(w * 0.5), barH = 6;
        int barX = (w - barW) / 2;
        g2.setColor(Theme.GAUGE_BG);
        g2.fillRoundRect(barX, barY, barW, barH, 3, 3);
        g2.setColor(Theme.ACCENT_GREEN);
        g2.fillRoundRect(barX, barY, (int)(barW * growth), barH, 3, 3);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(barX, barY, barW, barH, 3, 3);
        g2.setFont(Theme.FONT_LABEL);
        g2.setColor(Theme.TEXT_SECONDARY);
        g2.drawString(String.format("%.0f%%", growth * 100), barX + barW + 6, barY + 8);
    }

    private Color healthyGreen(double health) {
        int r = (int)(80  + (1 - health) * 120);
        int gv = (int)(150 + health * 80);
        int b = (int)(40);
        return new Color(Math.min(255,r), Math.min(255,gv), b);
    }
}
