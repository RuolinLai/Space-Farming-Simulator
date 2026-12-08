package spacefarm;

import javax.swing.*;
import java.awt.*;

/** End-of-mission report: outcome, grade, statistics and one improvement tip. */
public final class MissionResultDialog {
    public enum Choice { RETRY, NEW_MISSION, CLOSE }

    private MissionResultDialog() {}

    public static Choice show(Window owner, SimulationEngine sim, MissionConfig cfg) {
        boolean success = sim.missionComplete;
        Color accent = success ? Theme.ACCENT_GREEN : Theme.ACCENT_RED;
        Choice[] choice = { Choice.CLOSE };

        JDialog d = new JDialog(owner, success ? "Mission Complete" : "Mission Failed",
                                Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(22, 26, 20, 26));

        // ── Header: outcome + big grade ──────────────────────────────────────
        JPanel head = new JPanel(new BorderLayout(18, 0));
        head.setOpaque(false);
        JLabel grade = new JLabel(sim.grade(), SwingConstants.CENTER);
        grade.setFont(Theme.FONT_TITLE.deriveFont(54f));
        grade.setForeground(gradeColor(sim.grade()));
        grade.setPreferredSize(new Dimension(84, 84));
        grade.setBorder(BorderFactory.createLineBorder(Theme.alpha(gradeColor(sim.grade()), 160), 2));
        head.add(grade, BorderLayout.WEST);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel title = new JLabel(success ? "MISSION COMPLETE" : "MISSION FAILED",
            Icons.of(success ? Icons.Glyph.ROCKET : Icons.Glyph.ALERT, accent, 22), SwingConstants.LEFT);
        title.setIconTextGap(10);
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(accent);
        JLabel sub = new JLabel(success
            ? "The crew made it through all " + cfg.missionDays + " days."
            : String.format("The crop died on day %.1f of %d.", sim.missionDays, cfg.missionDays));
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.TEXT_SECONDARY);
        titles.add(title);
        titles.add(sub);
        head.add(titles, BorderLayout.CENTER);
        root.add(head, BorderLayout.NORTH);

        // ── Stats ────────────────────────────────────────────────────────────
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        JPanel stats = new JPanel(new GridLayout(0, 2, 12, 8));
        stats.setOpaque(false);
        stat(stats, "Food produced",        String.format("%.1f kg", sim.totalYield));
        stat(stats, "Harvests",             String.valueOf(sim.harvestCount));
        stat(stats, "Farm efficiency",      Units.pct(sim.efficiency()));
        stat(stats, "Average crop health",  Units.pct(sim.averageHealth()));
        stat(stats, "Time on RED alert",    Units.pct(sim.redAlertShare()));
        stat(stats, "Setup",                cfg.cropType.displayName + " × " + cfg.cropCount);
        body.add(stats, BorderLayout.NORTH);

        JTextArea tip = new JTextArea("Tip: " + sim.improvementTip());
        tip.setEditable(false);
        tip.setLineWrap(true);
        tip.setWrapStyleWord(true);
        tip.setColumns(40);   // fixes the width so pack() can work out how many wrapped lines it needs
        tip.setRows(3);
        tip.setFont(Theme.FONT_BODY);
        tip.setForeground(Theme.ACCENT_YELLOW);
        tip.setBackground(Theme.BG_PANEL);
        tip.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER),
            BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        body.add(tip, BorderLayout.CENTER);

        JLabel gradeInfo = new JLabel("Grade = food produced compared with a perfectly run farm of the same size.");
        gradeInfo.setFont(Theme.FONT_SMALL);
        gradeInfo.setForeground(Theme.TEXT_MUTED);
        body.add(gradeInfo, BorderLayout.SOUTH);
        root.add(body, BorderLayout.CENTER);

        // ── Buttons ──────────────────────────────────────────────────────────
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        UiKit.FlatButton close = new UiKit.FlatButton("View Station", null, Theme.TEXT_SECONDARY);
        UiKit.FlatButton design = new UiKit.FlatButton("New Mission", Icons.of(Icons.Glyph.ARROW_LEFT, Theme.ACCENT_BLUE, 14), Theme.ACCENT_BLUE);
        UiKit.FlatButton retry = new UiKit.FlatButton("Try Again", Icons.of(Icons.Glyph.ROCKET, Theme.BG_DARK, 16), Theme.ACCENT_GREEN).primary();
        retry.setFont(Theme.FONT_HEADER);
        close.addActionListener(e  -> { choice[0] = Choice.CLOSE;       d.dispose(); });
        design.addActionListener(e -> { choice[0] = Choice.NEW_MISSION; d.dispose(); });
        retry.addActionListener(e  -> { choice[0] = Choice.RETRY;       d.dispose(); });
        btns.add(close);
        btns.add(design);
        btns.add(retry);
        root.add(btns, BorderLayout.SOUTH);

        d.setContentPane(root);
        d.getRootPane().setDefaultButton(retry);
        d.pack();
        d.setSize(Math.max(d.getWidth(), 560), d.getHeight());
        d.setLocationRelativeTo(owner);
        d.setVisible(true);
        return choice[0];
    }

    private static void stat(JPanel p, String name, String value) {
        JLabel n = new JLabel(name);
        n.setFont(Theme.FONT_BODY);
        n.setForeground(Theme.TEXT_SECONDARY);
        JLabel v = new JLabel(value);
        v.setFont(Theme.FONT_VALUE);
        v.setForeground(Theme.TEXT_PRIMARY);
        p.add(n);
        p.add(v);
    }

    private static Color gradeColor(String g) {
        return switch (g) {
            case "A" -> Theme.ACCENT_GREEN;
            case "B" -> Theme.ACCENT_BLUE;
            case "C" -> Theme.ACCENT_YELLOW;
            case "D" -> Theme.ACCENT_ORANGE;
            default  -> Theme.ACCENT_RED;
        };
    }
}
