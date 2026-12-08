package spacefarm;

import javax.swing.*;
import java.awt.*;

public class MissionDesignScreen extends JFrame {
    private MissionConfig config = new MissionConfig();
    private CropType selectedCrop = CropType.LETTUCE;

    // Sliders
    private JSlider sliderCropCount, sliderGrowthSpeed, sliderEfficiency,
                    sliderAutomation, sliderRisk, sliderDays;
    private JLabel  lblCropCount, lblGrowthSpeed, lblEfficiency,
                    lblAutomation, lblRisk, lblDays;
    private JTextArea cropDesc;
    private JPanel  cropButtonPanel;

    public MissionDesignScreen() {
        setTitle("SPACE FARM SIMULATOR — Mission Design");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(800, 560));
        UiKit.fitToScreen(this, 1040, 760);
        getContentPane().setBackground(Theme.BG_DARK);
        buildUI();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(Theme.BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(22, 26, 20, 26));
        setContentPane(root);

        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(1, 2, 20, 0));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(16, 0, 16, 0));
        center.add(buildCropPanel());
        center.add(buildSliderPanel());
        root.add(UiKit.fitOrScroll(center), BorderLayout.CENTER);

        root.add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);

        JLabel title = new JLabel("MISSION DESIGN — Closed-Loop Agriculture Module");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.ACCENT_BLUE);
        title.setIcon(Icons.of(Icons.Glyph.BOLT, Theme.ACCENT_BLUE, 24));
        title.setIconTextGap(8);
        p.add(title, BorderLayout.WEST);

        UiKit.FlatButton help = new UiKit.FlatButton("How to Play",
            Icons.of(Icons.Glyph.HELP, Theme.ACCENT_BLUE, 16), Theme.ACCENT_BLUE);
        help.addActionListener(e -> GuideDialog.show(this));
        JPanel helpWrap = new JPanel(new GridBagLayout());
        helpWrap.setOpaque(false);
        helpWrap.add(help);
        p.add(helpWrap, BorderLayout.EAST);

        JLabel sub = new JLabel("Configure your space farm before launch");
        sub.setFont(Theme.FONT_BODY);
        sub.setBorder(BorderFactory.createEmptyBorder(4, 34, 0, 0));
        sub.setForeground(Theme.TEXT_SECONDARY);
        p.add(sub, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildCropPanel() {
        JPanel p = card("CROP SELECTION", Icons.Glyph.SPROUT);

        cropButtonPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        cropButtonPanel.setOpaque(false);

        for (CropType ct : CropType.values()) {
            UiKit.FlatButton btn = makeCropButton(ct);
            cropButtonPanel.add(btn);
        }
        p.add(cropButtonPanel, BorderLayout.CENTER);

        cropDesc = new JTextArea();
        cropDesc.setEditable(false);
        cropDesc.setFont(Theme.FONT_MONO);
        cropDesc.setForeground(Theme.TEXT_PRIMARY);
        cropDesc.setBackground(Theme.GAUGE_BG);
        cropDesc.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        cropDesc.setLineWrap(true);
        cropDesc.setWrapStyleWord(true);
        updateCropDesc();

        JScrollPane sp = UiKit.scroll(cropDesc);
        sp.setPreferredSize(new Dimension(0, 120));
        p.add(sp, BorderLayout.SOUTH);
        return p;
    }

    private UiKit.FlatButton makeCropButton(CropType ct) {
        UiKit.FlatButton btn = new UiKit.FlatButton(ct.displayName, Icons.crop(ct, 18), Theme.ACCENT_BLUE);
        btn.setFont(Theme.FONT_HEADER);
        btn.setIconTextGap(10);
        btn.setSelected(ct == selectedCrop);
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
            ((UiKit.FlatButton) comps[i]).setSelected(types[i] == selectedCrop);
        }
    }

    private void updateCropDesc() {
        CropType ct = selectedCrop;
        cropDesc.setText(
            ct.displayName + "\n" +
            ct.description + "\n\n" +
            String.format("Water: %.1fx  |  Nutrients: %.1fx  |  O₂ Output: %.1fx\n" +
                          "CO₂ Use: %.1fx  |  Stress Resistance: %.0f%%",
                ct.waterConsumption, ct.nutrientConsumption, ct.oxygenProduction,
                ct.co2Consumption, ct.stressResistance * 100)
        );
    }

    private JPanel buildSliderPanel() {
        JPanel p = card("MISSION PARAMETERS", Icons.Glyph.GEAR);

        JPanel sliders = new JPanel();
        sliders.setLayout(new BoxLayout(sliders, BoxLayout.Y_AXIS));
        sliders.setOpaque(false);

        sliderCropCount  = makeSlider(5, 80, 20);
        sliderGrowthSpeed = makeSlider(10, 100, 50);
        sliderEfficiency = makeSlider(0, 100, 50);
        sliderAutomation = makeSlider(0, 100, 50);
        sliderRisk       = makeSlider(0, 100, 50);
        sliderDays       = makeSlider(5, 40, 20);

        lblCropCount   = sliderLabel("Plant Count: 20");
        lblGrowthSpeed = sliderLabel("Growth Speed: 50 (Normal)");
        lblEfficiency  = sliderLabel("Resource Efficiency: 50%");
        lblAutomation  = sliderLabel("Automation Level: 50%");
        lblRisk        = sliderLabel("Risk Tolerance: 50 (Balanced)");
        lblDays        = sliderLabel(daysText(20));

        sliderCropCount.addChangeListener(e  -> { config.cropCount = sliderCropCount.getValue(); lblCropCount.setText("Plant Count: " + config.cropCount); });
        sliderGrowthSpeed.addChangeListener(e -> { config.growthSpeed = sliderGrowthSpeed.getValue(); lblGrowthSpeed.setText("Growth Speed: " + config.growthSpeed + (config.growthSpeed < 30 ? " (Slow)" : config.growthSpeed > 70 ? " (Fast)" : " (Normal)")); });
        sliderEfficiency.addChangeListener(e -> { config.resourceEfficiency = sliderEfficiency.getValue(); lblEfficiency.setText("Resource Efficiency: " + config.resourceEfficiency + "%"); });
        sliderAutomation.addChangeListener(e -> { config.automationLevel = sliderAutomation.getValue(); lblAutomation.setText("Automation Level: " + config.automationLevel + "%" + (config.automationLevel < 20 ? " (Manual)" : config.automationLevel > 70 ? " (Full Auto)" : "")); });
        sliderRisk.addChangeListener(e       -> { config.riskTolerance = sliderRisk.getValue(); lblRisk.setText("Risk Tolerance: " + config.riskTolerance + (config.riskTolerance < 30 ? " (Conservative)" : config.riskTolerance > 70 ? " (Aggressive)" : " (Balanced)")); });

        sliderDays.addChangeListener(e       -> { config.missionDays = sliderDays.getValue(); lblDays.setText(daysText(config.missionDays)); });

        addSliderRow(sliders, lblDays,        sliderDays,       "How long the crew must keep the farm running");
        addSliderRow(sliders, lblCropCount,   sliderCropCount,  "More plants = more food and O₂, but more water, CO₂ and power needed");
        addSliderRow(sliders, lblGrowthSpeed, sliderGrowthSpeed,"Simulated plant growth rate multiplier");
        addSliderRow(sliders, lblEfficiency,  sliderEfficiency, "Water & nutrient recycling efficiency");
        addSliderRow(sliders, lblAutomation,  sliderAutomation, "How fast the system tops up water and nutrients by itself (below 10% = off)");
        addSliderRow(sliders, lblRisk,        sliderRisk,       "How low water/nutrients may fall before automation refills them");

        p.add(sliders, BorderLayout.CENTER);
        return p;
    }

    private void addSliderRow(JPanel parent, JLabel lbl, JSlider slider, String tooltip) {
        JPanel row = new JPanel(new BorderLayout(0, 2));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        lbl.setToolTipText(tooltip);
        slider.setToolTipText(tooltip);
        row.add(lbl, BorderLayout.NORTH);
        row.add(slider, BorderLayout.CENTER);
        parent.add(row);
    }

    private JPanel buildFooter() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        p.setOpaque(false);

        JLabel note = new JLabel("Configure your mission above, then launch the simulation.");
        note.setFont(Theme.FONT_BODY);
        note.setForeground(Theme.TEXT_SECONDARY);
        p.add(note);

        UiKit.FlatButton launch = new UiKit.FlatButton("LAUNCH MISSION",
            Icons.of(Icons.Glyph.ROCKET, Theme.BG_DARK, 18), Theme.ACCENT_GREEN).primary();
        launch.setIconTextGap(10);
        launch.setFont(Theme.FONT_HEADER);
        launch.setBorder(BorderFactory.createEmptyBorder(11, 26, 11, 26));
        launch.addActionListener(e -> {
            config.cropType            = selectedCrop;
            config.cropCount           = sliderCropCount.getValue();
            config.growthSpeed         = sliderGrowthSpeed.getValue();
            config.resourceEfficiency  = sliderEfficiency.getValue();
            config.automationLevel     = sliderAutomation.getValue();
            config.riskTolerance       = sliderRisk.getValue();
            config.missionDays         = sliderDays.getValue();

            ControlRoomScreen ctrl = new ControlRoomScreen(config);
            ctrl.setVisible(true);
            dispose();
        });
        p.add(launch);
        return p;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private JPanel card(String title, Icons.Glyph glyph) {
        return new UiKit.Card(title, glyph, 14);
    }

    private static String daysText(int days) {
        return String.format("Mission Length: %d days (~%d min at 1×)", days,
                             Math.round(days * SimulationEngine.TICKS_PER_DAY / 600.0));
    }

    private JSlider makeSlider(int min, int max, int val) {
        return UiKit.slider(min, max, val);
    }

    private JLabel sliderLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_BODY);
        l.setForeground(Theme.TEXT_PRIMARY);
        l.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 0));
        return l;
    }
}
