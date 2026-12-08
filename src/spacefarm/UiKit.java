package spacefarm;

import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Self-painted Swing components for the dark theme. They draw themselves,
 * so the system Look & Feel (which ignores custom button colours on Windows)
 * can't turn them white.
 */
public final class UiKit {
    private UiKit() {}

    /** Global defaults: tooltips, option panes, etc. */
    public static void installDefaults() {
        UIManager.put("ToolTip.background", Theme.BG_CARD);
        UIManager.put("ToolTip.foreground", Theme.TEXT_PRIMARY);
        UIManager.put("ToolTip.font", Theme.FONT_SMALL);
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER),
            BorderFactory.createEmptyBorder(4, 8, 4, 8)));
    }

    // ── Small-screen support ─────────────────────────────────────────────────
    /** Size a window to (w, h) but never larger than the usable screen area. */
    public static void fitToScreen(Window win, int w, int h) {
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        win.setSize(Math.min(w, screen.width), Math.min(h, screen.height));
        win.setLocationRelativeTo(null);
    }

    /**
     * Wrap content so it stretches to fill the window, and scrolls instead of
     * being cut off when the window is smaller than the content needs.
     */
    public static JScrollPane fitOrScroll(JComponent content) {
        JPanel holder = new ScrollableHolder(content);
        JScrollPane sp = scroll(holder);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.BG_DARK);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 8));
        sp.getHorizontalScrollBar().setUI(darkBarUI());
        return sp;
    }

    private static class ScrollableHolder extends JPanel implements Scrollable {
        ScrollableHolder(JComponent content) {
            super(new BorderLayout());
            setOpaque(false);
            add(content, BorderLayout.CENTER);
        }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        // Stretch to the viewport when it is big enough, otherwise keep the preferred size and scroll.
        public boolean getScrollableTracksViewportWidth() {
            return getParent() instanceof JViewport vp && vp.getWidth() >= getPreferredSize().width;
        }
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport vp && vp.getHeight() >= getPreferredSize().height;
        }
    }

    // ── Card panel ───────────────────────────────────────────────────────────
    public static class Card extends JPanel {
        public Card(String title, Icons.Glyph glyph, int gap) {
            super(new BorderLayout(0, gap));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(12, 14, 14, 14));
            JLabel t = new JLabel(title, Icons.of(glyph, Theme.ACCENT_BLUE, 16), SwingConstants.LEFT);
            t.setFont(Theme.FONT_HEADER);
            t.setForeground(Theme.TEXT_PRIMARY);
            t.setIconTextGap(9);
            t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 0, 8, 0)));
            add(t, BorderLayout.NORTH);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.BG_PANEL);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.dispose();
        }
    }

    // ── Flat button ──────────────────────────────────────────────────────────
    public static class FlatButton extends JButton {
        private Color accent;
        private boolean hover, alert, selected, primary;

        public FlatButton(String text, Icon icon, Color accent) {
            super(text, icon);
            this.accent = accent;
            setFont(Theme.FONT_BODY);
            setForeground(Theme.TEXT_PRIMARY);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);   // keyboard shortcuts (Space) go to the window, not the last clicked button
            setOpaque(false);
            setRolloverEnabled(true);
            setIconTextGap(8);
            setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true;  repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
        }

        /** Solid filled style, for the main call-to-action. */
        public FlatButton primary() { primary = true; repaint(); return this; }

        /** Red pulsing style used when the related device has failed. */
        public void setAlert(boolean a) { if (alert != a) { alert = a; repaint(); } }

        @Override public void setSelected(boolean s) { selected = s; repaint(); }
        @Override public boolean isSelected() { return selected; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            Color a = alert ? Theme.ACCENT_RED : accent;
            boolean pressed = getModel().isPressed();

            Color fill, line;
            if (primary) {
                fill = pressed ? a.darker() : hover ? a.brighter() : a;
                line = a.brighter();
            } else if (selected) {
                fill = Theme.alpha(a, pressed ? 110 : 80);
                line = a;
            } else {
                int base = alert ? 70 : 28;
                fill = Theme.alpha(a, pressed ? base + 50 : hover ? base + 30 : base);
                line = Theme.alpha(a, hover || alert ? 230 : 140);
            }
            RoundRectangle2D r = new RoundRectangle2D.Double(0.5, 0.5, w - 1.5, h - 1.5, 10, 10);
            g2.setColor(Theme.BG_CARD);
            if (!primary) g2.fill(r);
            g2.setColor(fill);
            g2.fill(r);
            g2.setStroke(new BasicStroke(selected ? 2f : 1.2f));
            g2.setColor(line);
            g2.draw(r);
            g2.dispose();

            setForeground(primary ? Theme.BG_DARK : (selected || alert) ? Color.WHITE : Theme.TEXT_PRIMARY);
            super.paintComponent(g);
        }
    }

    // ── Slider ───────────────────────────────────────────────────────────────
    public static JSlider slider(int min, int max, int val) {
        JSlider s = new JSlider(min, max, val);
        s.setOpaque(false);
        s.setFocusable(false);
        s.setUI(new BasicSliderUI(s) {
            @Override public void paintFocus(Graphics g) {}
            // The thumb rect includes room for the glow ring: Swing only repaints this rect while
            // dragging, so anything drawn outside it would be left behind as a trail.
            @Override protected Dimension getThumbSize() { return new Dimension(24, 24); }

            @Override public void paintTrack(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int cy = trackRect.y + trackRect.height / 2;
                g2.setColor(Theme.GAUGE_BG);
                g2.fillRoundRect(trackRect.x, cy - 3, trackRect.width, 6, 6, 6);
                g2.setColor(Theme.BORDER);
                g2.drawRoundRect(trackRect.x, cy - 3, trackRect.width, 6, 6, 6);
                int fillW = thumbRect.x + thumbRect.width / 2 - trackRect.x;
                g2.setPaint(new GradientPaint(trackRect.x, 0, Theme.ACCENT_BLUE.darker(),
                                              trackRect.x + Math.max(1, fillW), 0, Theme.ACCENT_BLUE));
                g2.fillRoundRect(trackRect.x, cy - 3, fillW, 6, 6, 6);
                g2.dispose();
            }

            @Override public void paintThumb(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int x = thumbRect.x + (thumbRect.width - 24) / 2;
                int y = thumbRect.y + (thumbRect.height - 24) / 2;
                g2.setColor(Theme.alpha(Theme.ACCENT_BLUE, 60));
                g2.fillOval(x, y, 24, 24);
                g2.setColor(Theme.TEXT_PRIMARY);
                g2.fillOval(x + 3, y + 3, 18, 18);
                g2.setColor(Theme.ACCENT_BLUE);
                g2.setStroke(new BasicStroke(3f));
                g2.drawOval(x + 4, y + 4, 16, 16);
                g2.dispose();
            }
        });
        // The filled part of the track changes too, so repaint the whole slider on every change
        s.addChangeListener(e -> s.repaint());
        return s;
    }

    // ── Scroll pane with a slim dark scrollbar ───────────────────────────────
    public static JScrollPane scroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.getViewport().setBackground(Theme.GAUGE_BG);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JScrollBar bar = sp.getVerticalScrollBar();
        bar.setPreferredSize(new Dimension(8, 0));
        bar.setUnitIncrement(12);
        bar.setUI(darkBarUI());
        return sp;
    }

    private static BasicScrollBarUI darkBarUI() {
        return new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                thumbColor = Theme.BORDER;
                trackColor = Theme.GAUGE_BG;
            }
            @Override protected JButton createDecreaseButton(int o) { return zeroButton(); }
            @Override protected JButton createIncreaseButton(int o) { return zeroButton(); }
            @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                if (r.isEmpty()) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isThumbRollover() ? Theme.TEXT_MUTED : Theme.BORDER);
                g2.fillRoundRect(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 6, 6);
                g2.dispose();
            }
            @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                g.setColor(Theme.GAUGE_BG);
                g.fillRect(r.x, r.y, r.width, r.height);
            }
            private JButton zeroButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                return b;
            }
        };
    }
}
