package spacefarm;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Small vector icons drawn with Java2D, used instead of emoji so the UI
 * renders the same on every platform and font.
 */
public final class Icons {

    public enum Glyph {
        BARS, WRENCH, DROP, FLASK, BUBBLES, WIND, CHART, SPROUT, ORBIT,
        THERMOMETER, GEAR, BATTERY, ALERT, LOG, ROCKET, BOLT, SUN, MOON, HEX, ARROW_LEFT, HELP, PAUSE, PLAY
    }

    private Icons() {}

    public static Icon of(Glyph glyph, Color color) {
        return of(glyph, color, 14);
    }

    public static Icon of(Glyph glyph, Color color, int size) {
        return new VectorIcon(glyph, color, size);
    }

    /** A filled colour swatch for a crop type (no emoji). */
    public static Icon crop(CropType ct, int size) {
        return new Icon() {
            public int getIconWidth()  { return size; }
            public int getIconHeight() { return size; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setColor(ct.color);
                g2.fill(new Ellipse2D.Double(1, 1, size - 2, size - 2));
                g2.setColor(ct.color.darker());
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new Ellipse2D.Double(1, 1, size - 2, size - 2));
                g2.dispose();
            }
        };
    }

    private record VectorIcon(Glyph glyph, Color color, int size) implements Icon {
        public int getIconWidth()  { return size; }
        public int getIconHeight() { return size; }

        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            double s = size / 16.0;          // all glyphs are designed on a 16x16 grid
            g2.scale(s, s);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(g2);
            g2.dispose();
        }

        private void draw(Graphics2D g) {
            switch (glyph) {
                case BARS -> {
                    g.fill(new Rectangle2D.Double(2, 9, 3, 5));
                    g.fill(new Rectangle2D.Double(6.5, 5, 3, 9));
                    g.fill(new Rectangle2D.Double(11, 2, 3, 12));
                }
                case WRENCH -> {
                    g.draw(new Line2D.Double(3, 13, 9, 7));
                    g.draw(new Arc2D.Double(8, 2, 6, 6, 120, 290, Arc2D.OPEN));
                }
                case DROP -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(8, 1.5);
                    p.curveTo(8, 1.5, 3, 7.5, 3, 10);
                    p.curveTo(3, 13, 5.5, 15, 8, 15);
                    p.curveTo(10.5, 15, 13, 13, 13, 10);
                    p.curveTo(13, 7.5, 8, 1.5, 8, 1.5);
                    p.closePath();
                    g.fill(p);
                }
                case FLASK -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(6, 2); p.lineTo(6, 7); p.lineTo(2.5, 14); p.lineTo(13.5, 14);
                    p.lineTo(10, 7); p.lineTo(10, 2);
                    g.draw(p);
                    g.draw(new Line2D.Double(5, 2, 11, 2));
                    g.fill(new Rectangle2D.Double(4.5, 10.5, 7, 3));
                }
                case BUBBLES -> {
                    g.draw(new Ellipse2D.Double(2, 6, 7, 7));
                    g.draw(new Ellipse2D.Double(9.5, 2, 4.5, 4.5));
                    g.draw(new Ellipse2D.Double(10.5, 10, 3.5, 3.5));
                }
                case WIND -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(1.5, 6); p.lineTo(10, 6); p.curveTo(13, 6, 13, 2, 10.5, 2.5);
                    g.draw(p);
                    Path2D q = new Path2D.Double();
                    q.moveTo(1.5, 10); q.lineTo(12, 10); q.curveTo(15, 10, 15, 14, 12.5, 13.5);
                    g.draw(q);
                }
                case CHART -> {
                    g.draw(new Line2D.Double(2, 2, 2, 14));
                    g.draw(new Line2D.Double(2, 14, 14, 14));
                    Path2D p = new Path2D.Double();
                    p.moveTo(4, 11); p.lineTo(7, 7); p.lineTo(10, 9); p.lineTo(14, 3);
                    g.draw(p);
                }
                case SPROUT -> {
                    g.draw(new Line2D.Double(8, 15, 8, 7));
                    Path2D l = new Path2D.Double();
                    l.moveTo(8, 8); l.curveTo(8, 4, 5, 2, 2, 2.5); l.curveTo(2, 6, 4.5, 8, 8, 8);
                    g.fill(l);
                    Path2D r = new Path2D.Double();
                    r.moveTo(8, 10); r.curveTo(8, 6.5, 11, 4.5, 14, 5); r.curveTo(14, 8.5, 11.5, 10, 8, 10);
                    g.fill(r);
                }
                case ORBIT -> {
                    g.fill(new Ellipse2D.Double(5, 5, 6, 6));
                    AffineTransform old = g.getTransform();
                    g.rotate(Math.toRadians(-25), 8, 8);
                    g.draw(new Ellipse2D.Double(1, 5.5, 14, 5));
                    g.setTransform(old);
                }
                case THERMOMETER -> {
                    g.draw(new RoundRectangle2D.Double(6, 1.5, 4, 9, 4, 4));
                    g.fill(new Ellipse2D.Double(4.5, 9.5, 7, 6));
                    g.draw(new Line2D.Double(8, 5, 8, 11));
                }
                case GEAR -> {
                    for (int i = 0; i < 8; i++) {
                        double a = Math.toRadians(i * 45);
                        g.draw(new Line2D.Double(8 + 4.5 * Math.cos(a), 8 + 4.5 * Math.sin(a),
                                                 8 + 7 * Math.cos(a), 8 + 7 * Math.sin(a)));
                    }
                    g.draw(new Ellipse2D.Double(3.5, 3.5, 9, 9));
                    g.fill(new Ellipse2D.Double(6.5, 6.5, 3, 3));
                }
                case BATTERY -> {
                    g.draw(new RoundRectangle2D.Double(1.5, 4.5, 11.5, 7, 2, 2));
                    g.fill(new Rectangle2D.Double(13.5, 6.5, 1.5, 3));
                    g.fill(new Rectangle2D.Double(3.5, 6.5, 6, 3));
                }
                case ALERT -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(8, 1.5); p.lineTo(15, 14); p.lineTo(1, 14); p.closePath();
                    g.draw(p);
                    g.draw(new Line2D.Double(8, 6, 8, 9.5));
                    g.fill(new Ellipse2D.Double(7.1, 11, 1.8, 1.8));
                }
                case LOG -> {
                    g.draw(new RoundRectangle2D.Double(2.5, 1.5, 11, 13, 2, 2));
                    g.draw(new Line2D.Double(5, 5, 11, 5));
                    g.draw(new Line2D.Double(5, 8, 11, 8));
                    g.draw(new Line2D.Double(5, 11, 9, 11));
                }
                case ROCKET -> {
                    AffineTransform old = g.getTransform();
                    g.rotate(Math.toRadians(45), 8, 8);   // tilted, pointing up-right
                    Path2D body = new Path2D.Double();
                    body.moveTo(8, 0.5);
                    body.curveTo(10.2, 2.5, 10.2, 6, 10, 11);
                    body.lineTo(6, 11);
                    body.curveTo(5.8, 6, 5.8, 2.5, 8, 0.5);
                    body.closePath();
                    Area a = new Area(body);
                    a.subtract(new Area(new Ellipse2D.Double(6.9, 4.2, 2.2, 2.2)));   // window
                    g.fill(a);
                    Path2D fins = new Path2D.Double();
                    fins.moveTo(6, 7.5); fins.lineTo(3.5, 12); fins.lineTo(6, 11); fins.closePath();
                    fins.moveTo(10, 7.5); fins.lineTo(12.5, 12); fins.lineTo(10, 11); fins.closePath();
                    g.fill(fins);
                    g.draw(new Line2D.Double(8, 12.5, 8, 15));                       // exhaust
                    g.setTransform(old);
                }
                case BOLT -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(9.5, 1); p.lineTo(3.5, 9); p.lineTo(7.5, 9); p.lineTo(6.5, 15);
                    p.lineTo(12.5, 7); p.lineTo(8.5, 7); p.closePath();
                    g.fill(p);
                }
                case SUN -> {
                    g.fill(new Ellipse2D.Double(5, 5, 6, 6));
                    for (int i = 0; i < 8; i++) {
                        double a = Math.toRadians(i * 45);
                        g.draw(new Line2D.Double(8 + 5 * Math.cos(a), 8 + 5 * Math.sin(a),
                                                 8 + 7 * Math.cos(a), 8 + 7 * Math.sin(a)));
                    }
                }
                case MOON -> {
                    Area a = new Area(new Ellipse2D.Double(2, 2, 12, 12));
                    a.subtract(new Area(new Ellipse2D.Double(5.5, 0.5, 11, 11)));
                    g.fill(a);
                }
                case HEX -> {
                    Path2D p = new Path2D.Double();
                    for (int i = 0; i < 6; i++) {
                        double a = Math.toRadians(60 * i - 90);
                        double px = 8 + 6.5 * Math.cos(a), py = 8 + 6.5 * Math.sin(a);
                        if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
                    }
                    p.closePath();
                    g.fill(p);
                }
                case PAUSE -> {
                    g.fill(new RoundRectangle2D.Double(3.5, 2.5, 3.2, 11, 1.2, 1.2));
                    g.fill(new RoundRectangle2D.Double(9.3, 2.5, 3.2, 11, 1.2, 1.2));
                }
                case PLAY -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(4.5, 2.5); p.lineTo(13, 8); p.lineTo(4.5, 13.5); p.closePath();
                    g.fill(p);
                }
                case HELP -> {
                    g.draw(new Ellipse2D.Double(1.5, 1.5, 13, 13));
                    Path2D q = new Path2D.Double();
                    q.moveTo(5.8, 6.2);
                    q.curveTo(5.8, 3.6, 10.2, 3.6, 10.2, 6.2);
                    q.curveTo(10.2, 7.8, 8, 7.8, 8, 9.6);
                    g.draw(q);
                    g.fill(new Ellipse2D.Double(7.1, 11, 1.8, 1.8));
                }
                case ARROW_LEFT -> {
                    g.draw(new Line2D.Double(14, 8, 2.5, 8));
                    Path2D p = new Path2D.Double();
                    p.moveTo(7, 3.5); p.lineTo(2.5, 8); p.lineTo(7, 12.5);
                    g.draw(p);
                }
            }
        }
    }
}
