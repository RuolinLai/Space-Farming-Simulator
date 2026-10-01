package spacefarm;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;

public class MissionDesignScreen extends JFrame {
    private MissionConfig config = new MissionConfig();
    private CropType selectedCrop = CropType.LETTUCE;

    // Sliders
    private JSlider sliderCropCount, sliderGrowthSpeed, sliderEfficiency,
                    sliderAutomation, sliderRisk;
    private JLabel  lblCropCount, lblGrowthSpeed, lblEfficiency,
                    lblAutomation, lblRisk;
    private JTextArea cropDesc;
    private JPanel  cropButtonPanel;

    public MissionDesignScreen() {
        setTitle("SPACE FARM SIMULATOR — Mission Design");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 680);
        setLocationRelativeTo(null);
        setResizable(false);
        getContentPane().setBackground(Theme.BG_DARK);
        buildUI();
    }
    public  JSlider getSliderCropCount()
    {
        return sliderCropCount;

    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(Theme.BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        setContentPane(root);

        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(1, 2, 20, 0));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(16, 0, 16, 0));
        center.add(buildCropPanel());
        center.add(buildSliderPanel());
        root.add(center, BorderLayout.CENTER);

        root.add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);

        JLabel title = new JLabel("⚡ MISSION DESIGN — Closed-Loop Agriculture Module");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.ACCENT_BLUE);
        p.add(title, BorderLayout.WEST);

        JLabel sub = new JLabel("Configure your space farm before launch");
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(Theme.TEXT_SECONDARY);
        p.add(sub, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildCropPanel() {
        JPanel p = card("🌱 CROP SELECTION");

        cropButtonPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        cropButtonPanel.setOpaque(false);

        for (CropType ct : CropType.values()) {
            JButton btn = makeCropButton(ct);
            cropButtonPanel.add(btn);
        }
        p.add(cropButtonPanel, BorderLayout.CENTER);

        cropDesc = new JTextArea();
        cropDesc.setEditable(false);
        cropDesc.setFont(Theme.FONT_SMALL);
        cropDesc.setForeground(Theme.TEXT_SECONDARY);
        cropDesc.setBackground(Theme.GAUGE_BG);
        cropDesc.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        cropDesc.setLineWrap(true);
        cropDesc.setWrapStyleWord(true);
        updateCropDesc();

        JScrollPane sp = new JScrollPane(cropDesc);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.setPreferredSize(new Dimension(0, 90));
        p.add(sp, BorderLayout.SOUTH);
        return p;
    }

    private JButton makeCropButton(CropType ct) {
        JButton btn = new JButton(ct.icon + " " + ct.displayName);
        btn.setFont(Theme.FONT_BODY);
        btn.setBackground(ct == selectedCrop ? Theme.ACCENT_BLUE.darker() : Theme.BG_CARD);
        btn.setForeground(ct == selectedCrop ? Color.WHITE : Theme.TEXT_SECONDARY);
        btn.setBorder(BorderFactory.createLineBorder(ct == selectedCrop ? Theme.ACCENT_BLUE : Theme.BORDER));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> {
            selectedCrop = ct;
            config.cropType = ct;
            refreshCropButtons();
            updateCropDesc();
        });
        return btn;
    }

    private void refreshCropButtons() {
        Component[] comps = cropButtonPanel.getComponents();
        CropType[] types = CropType.values();
        for (int i = 0; i < comps.length; i++) {
            JButton b = (JButton) comps[i];
            CropType ct = types[i];
            boolean sel = ct == selectedCrop;
            b.setBackground(sel ? Theme.ACCENT_BLUE.darker() : Theme.BG_CARD);
            b.setForeground(sel ? Color.WHITE : Theme.TEXT_SECONDARY);
            b.setBorder(BorderFactory.createLineBorder(sel ? Theme.ACCENT_BLUE : Theme.BORDER));
        }
    }

    private void updateCropDesc() {
        CropType ct = selectedCrop;
        cropDesc.setText(
            ct.icon + " " + ct.displayName + "\n" +
            ct.description + "\n\n" +
            String.format("Water: %.1fx  |  Nutrients: %.1fx  |  O₂ Output: %.1fx\n" +
                          "CO₂ Use: %.1fx  |  Stress Resistance: %.0f%%",
                ct.waterConsumption, ct.nutrientConsumption, ct.oxygenProduction,
                ct.co2Consumption, ct.stressResistance * 100)
        );
    }

    private JPanel buildSliderPanel() {
        JPanel p = card("⚙️ MISSION PARAMETERS");

        JPanel sliders = new JPanel();
        sliders.setLayout(new BoxLayout(sliders, BoxLayout.Y_AXIS));
        sliders.setOpaque(false);

        sliderCropCount  = makeSlider(5, 80, 20);
        sliderGrowthSpeed = makeSlider(10, 100, 50);
        sliderEfficiency = makeSlider(0, 100, 50);
        sliderAutomation = makeSlider(0, 100, 50);
        sliderRisk       = makeSlider(0, 100, 50);

        lblCropCount   = sliderLabel("Plant Count: 20");
        lblGrowthSpeed = sliderLabel("Growth Speed: 50 (Normal)");
        lblEfficiency  = sliderLabel("Resource Efficiency: 50%");
        lblAutomation  = sliderLabel("Automation Level: 50%");
        lblRisk        = sliderLabel("Risk Tolerance: 50 (Balanced)");

        sliderCropCount.addChangeListener(e  -> { config.cropCount = sliderCropCount.getValue(); lblCropCount.setText("Plant Count: " + config.cropCount); });
        sliderGrowthSpeed.addChangeListener(e -> { config.growthSpeed = sliderGrowthSpeed.getValue(); lblGrowthSpeed.setText("Growth Speed: " + config.growthSpeed + (config.growthSpeed < 30 ? " (Slow)" : config.growthSpeed > 70 ? " (Fast)" : " (Normal)")); });
        sliderEfficiency.addChangeListener(e -> { config.resourceEfficiency = sliderEfficiency.getValue(); lblEfficiency.setText("Resource Efficiency: " + config.resourceEfficiency + "%"); });
        sliderAutomation.addChangeListener(e -> { config.automationLevel = sliderAutomation.getValue(); lblAutomation.setText("Automation Level: " + config.automationLevel + "%" + (config.automationLevel < 20 ? " (Manual)" : config.automationLevel > 70 ? " (Full Auto)" : "")); });
        sliderRisk.addChangeListener(e       -> { config.riskTolerance = sliderRisk.getValue(); lblRisk.setText("Risk Tolerance: " + config.riskTolerance + (config.riskTolerance < 30 ? " (Conservative)" : config.riskTolerance > 70 ? " (Aggressive)" : " (Balanced)")); });

        addSliderRow(sliders, lblCropCount,   sliderCropCount,  "Number of hydroponic plant slots in the module");
        addSliderRow(sliders, lblGrowthSpeed, sliderGrowthSpeed,"Simulated plant growth rate multiplier");
        addSliderRow(sliders, lblEfficiency,  sliderEfficiency, "Water & nutrient recycling efficiency");
        addSliderRow(sliders, lblAutomation,  sliderAutomation, "How aggressively the system auto-refills resources");
        addSliderRow(sliders, lblRisk,        sliderRisk,       "Alert thresholds — lower = more cautious warnings");

        p.add(sliders, BorderLayout.CENTER);
        return p;
    }

    private void addSliderRow(JPanel parent, JLabel lbl, JSlider slider, String tooltip) {
        JPanel row = new JPanel(new BorderLayout(0, 2));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        lbl.setToolTipText(tooltip);
        slider.setToolTipText(tooltip);
        row.add(lbl, BorderLayout.NORTH);
        row.add(slider, BorderLayout.CENTER);
        parent.add(row);
    }

    private JPanel buildFooter() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        p.setOpaque(false);

        JLabel note = new JLabel("Configure your mission above, then launch the simulation.");
        note.setFont(Theme.FONT_SMALL);
        note.setForeground(Theme.TEXT_SECONDARY);
        p.add(note);

        JButton launch = new JButton("🚀  LAUNCH MISSION");
        launch.setFont(Theme.FONT_HEADER);
        launch.setBackground(Theme.ACCENT_GREEN.darker());
        launch.setForeground(Color.WHITE);
        launch.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.ACCENT_GREEN),
            BorderFactory.createEmptyBorder(10, 24, 10, 24)
        ));
        launch.setFocusPainted(false);
        launch.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        launch.addActionListener(e -> {
            config.cropType            = selectedCrop;
            config.cropCount           = sliderCropCount.getValue();
            config.growthSpeed         = sliderGrowthSpeed.getValue();
            config.resourceEfficiency  = sliderEfficiency.getValue();
            config.automationLevel     = sliderAutomation.getValue();
            config.riskTolerance       = sliderRisk.getValue();

            ControlRoomScreen ctrl = new ControlRoomScreen(config);
            ctrl.setVisible(true);
            dispose();
        });
        p.add(launch);
        return p;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(Theme.BG_PANEL);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER),
            BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));
        JLabel t = new JLabel(title);
        t.setFont(Theme.FONT_HEADER);
        t.setForeground(Theme.ACCENT_BLUE);
        t.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        p.add(t, BorderLayout.NORTH);
        return p;
    }

    private JSlider makeSlider(int min, int max, int val) {
        JSlider s = new JSlider(min, max, val);
        s.setOpaque(false);
        s.setForeground(Theme.ACCENT_BLUE);
        return s;
    }

    private JLabel sliderLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_BODY);
        l.setForeground(Theme.TEXT_PRIMARY);
        return l;
    }
}
