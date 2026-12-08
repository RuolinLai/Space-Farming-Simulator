package spacefarm;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.DoubleFunction;

public class SparklinePanel extends JPanel {
    private static final int HISTORY = 120;
    private final Deque<Double> data = new ArrayDeque<>();
    private Color lineColor;
    private String label;
    private DoubleFunction<String> formatter = v -> String.format("%.0f%%", v * 100);

    public SparklinePanel(String label, Color lineColor) {
        this.label     = label;
        this.lineColor = lineColor;
        setOpaque(false);
        setPreferredSize(new Dimension(200, 62));
    }

    /** Format the latest reading in real units. */
    public void setFormatter(DoubleFunction<String> f) { this.formatter = f; }

    public void addValue(double v) {
        data.addLast(Math.max(0, Math.min(1, v)));
        if (data.size() > HISTORY) data.pollFirst();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (data.size() < 2) return;
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        int pad = 22;

        // Background
        g2.setColor(Theme.GAUGE_BG);
        g2.fillRoundRect(0, 0, w, h - pad, 5, 5);

        // Grid line at 50%
        g2.setColor(new Color(255,255,255,20));
        int midY = (h - pad) / 2;
        float[] dash = {3f, 4f};
        g2.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 0, dash, 0));
        g2.drawLine(0, midY, w, midY);
        g2.setStroke(new BasicStroke(1.5f));

        // Area fill
        Double[] arr = data.toArray(new Double[0]);
        int n = arr.length;
        GeneralPath fill = new GeneralPath();
        fill.moveTo(0, h - pad);
        for (int i = 0; i < n; i++) {
            float x = (float) i / (n - 1) * w;
            float y = (float)((1 - arr[i]) * (h - pad));
            if (i == 0) fill.lineTo(x, y); else fill.lineTo(x, y);
        }
        fill.lineTo(w, h - pad);
        fill.closePath();
        g2.setColor(new Color(lineColor.getRed(), lineColor.getGreen(), lineColor.getBlue(), 30));
        g2.fill(fill);

        // Line
        g2.setColor(lineColor);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 1; i < n; i++) {
            float x1 = (float)(i-1) / (n-1) * w;
            float y1 = (float)((1 - arr[i-1]) * (h - pad));
            float x2 = (float)i / (n-1) * w;
            float y2 = (float)((1 - arr[i]) * (h - pad));
            g2.drawLine((int)x1, (int)y1, (int)x2, (int)y2);
        }

        // Label
        g2.setFont(Theme.FONT_LABEL);
        g2.setColor(Theme.TEXT_SECONDARY);
        g2.drawString(label, 3, h - 5);
        g2.setFont(Theme.FONT_VALUE);

        // Last value
        String last = formatter.apply(arr[n-1]);
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(lineColor);
        g2.drawString(last, w - fm.stringWidth(last) - 2, h - 5);
    }
}
