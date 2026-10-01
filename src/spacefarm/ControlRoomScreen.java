package spacefarm;

import java.awt.*;
import java.util.List;
import javax.swing.*;

public class ControlRoomScreen extends JFrame {
    private final MissionConfig cfg;
    private final SimulationEngine sim;
    private JLabel lblYield;

    // Gauges
    private GaugePanel gaugeWater, gaugeNutrients, gaugeO2, gaugeCO2,
                       gaugeBattery, gaugePump, gaugeRecycler, gaugeLight;

    // Sparklines
    private SparklinePanel sparkWater, sparkO2, sparkCO2, sparkTemp;

    // Status labels
    private JLabel lblTemp, lblLightLevel, lblCropGrowth, lblCropHealth;
    private JLabel lblMissionStatus, lblOrbitPhase, lblHarvest;

    // Alert panel
    private JPanel alertPanel;
    private JTextArea eventLog;

    // Orbital + Crop visuals
    private OrbitalClockPanel orbitalClock;
    private CropVisualPanel   cropVisual;

    // Device status buttons
    private JButton btnRepairPump, btnRepairRecycler, btnRepairLight;
    private JButton btnRefillWater, btnRefillNutrients, btnVentCO2;
    private JButton btnCollectOxygen;

    private Timer simTimer;
    private int sparkTick = 0;

    public ControlRoomScreen(MissionConfig cfg) {
        this.cfg = cfg;
        this.sim = new SimulationEngine(cfg);
        setTitle("SPACE FARM — Control Room  |  " + cfg.cropType.displayName + " × " + cfg.cropCount);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 820);
        setLocationRelativeTo(null);
        setResizable(true);
        getContentPane().setBackground(Theme.BG_DARK);
        buildUI();
        startSimulation();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBackground(Theme.BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        setContentPane(root);

        root.add(buildTopBar(),    BorderLayout.NORTH);
        root.add(buildMainArea(),  BorderLayout.CENTER);
        root.add(buildBottomBar(), BorderLayout.SOUTH);
    }

    // ── Top bar: mission status + alert banner ────────────────────────────────
    private JPanel buildTopBar() {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        lblMissionStatus = label("⬢ CLOSED-LOOP AGRICULTURE MODULE — OPERATIONAL", Theme.ACCENT_GREEN, Theme.FONT_HEADER);
        p.add(lblMissionStatus, BorderLayout.WEST);

        alertPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        alertPanel.setOpaque(false);
        p.add(alertPanel, BorderLayout.EAST);
        return p;
    }

    // ── Main area: 3 columns ──────────────────────────────────────────────────
    private JPanel buildMainArea() {
        JPanel p = new JPanel(new GridLayout(1, 3, 10, 0));
        p.setOpaque(false);
        p.add(buildLeftColumn());
        p.add(buildCenterColumn());
        p.add(buildRightColumn());
        return p;
    }

    // ── LEFT: Resource gauges + sparklines ───────────────────────────────────
    private JPanel buildLeftColumn() {
        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setOpaque(false);

        // Vertical gauges row
        JPanel gaugeRow = card("📊 RESOURCE LEVELS");
        JPanel gauges = new JPanel(new GridLayout(1, 4, 6, 0));
        gauges.setOpaque(false);
        gaugeWater     = new GaugePanel("WATER",     "%", true);
        gaugeNutrients = new GaugePanel("NUTRIENTS", "%", true);
        gaugeO2        = new GaugePanel("O₂",        "%", true);
        gaugeCO2       = new GaugePanel("CO₂",       "%", true);
        gaugeWater.setBarColor(Theme.ACCENT_BLUE);
        gaugeNutrients.setBarColor(Theme.ACCENT_PURPLE);
        gaugeO2.setBarColor(Theme.ACCENT_GREEN);
        gaugeCO2.setBarColor(Theme.ACCENT_ORANGE);
        gauges.add(gaugeWater); gauges.add(gaugeNutrients);
        gauges.add(gaugeO2);    gauges.add(gaugeCO2);
        ((BorderLayout)gaugeRow.getLayout()).getLayoutComponent(BorderLayout.NORTH); // title
        gaugeRow.add(gauges, BorderLayout.CENTER);
        col.add(gaugeRow);
        col.add(Box.createVerticalStrut(8));

        // Manual controls
        JPanel ctrl = card("🔧 MANUAL CONTROLS");

        JPanel btns = new JPanel(new GridLayout(4, 1, 0, 6));
        btns.setOpaque(false);

        btnRefillWater     = ctrlButton("💧 Refill Water", Theme.ACCENT_BLUE);

        btnRefillNutrients = ctrlButton("🧪 Dose Nutrients", Theme.ACCENT_PURPLE);

        btnCollectOxygen   = ctrlButton("🫧 Collect Oxygen", Theme.ACCENT_GREEN);

        btnVentCO2         = ctrlButton("🌬️ Vent CO₂", Theme.ACCENT_ORANGE);


        btnRefillWater.addActionListener(e ->
                sim.manualRefillWater());

        btnRefillNutrients.addActionListener(e ->
                sim.manualRefillNutrients());

        btnCollectOxygen.addActionListener(e ->
                sim.collectOxygen());

        btnVentCO2.addActionListener(e ->
                sim.ventCO2());


        btns.add(btnRefillWater);
        btns.add(btnRefillNutrients);
        btns.add(btnCollectOxygen);
        btns.add(btnVentCO2);


        ctrl.add(btns, BorderLayout.CENTER);
        col.add(ctrl);


        // Sparklines
        JPanel sparks = card("📈 TELEMETRY");
        JPanel sg = new JPanel(new GridLayout(4, 1, 0, 4));
        sg.setOpaque(false);
        sparkWater = new SparklinePanel("H₂O",  Theme.ACCENT_BLUE);
        sparkO2    = new SparklinePanel("O₂",   Theme.ACCENT_GREEN);
        sparkCO2   = new SparklinePanel("CO₂",  Theme.ACCENT_ORANGE);
        sparkTemp  = new SparklinePanel("TEMP", Theme.ACCENT_YELLOW);
        sg.add(sparkWater); sg.add(sparkO2); sg.add(sparkCO2); sg.add(sparkTemp);
        sparks.add(sg, BorderLayout.CENTER);
        col.add(sparks);

        return col;
    }

    // ── CENTER: Crop visual + orbit clock + temp/light ───────────────────────
    private JPanel buildCenterColumn() {
        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setOpaque(false);

        // Crop visual
        JPanel cropCard = card("🌱 HYDROPONIC MODULE");
        cropVisual = new CropVisualPanel();
        cropVisual.setAlignmentX(Component.CENTER_ALIGNMENT);
        cropCard.add(cropVisual, BorderLayout.CENTER);

        JPanel cropStats = new JPanel(new GridLayout(2, 2, 6, 4));
        cropStats.setOpaque(false);
        lblCropGrowth = label("Growth: 0%",   Theme.ACCENT_PURPLE,  Theme.FONT_BODY);
        lblCropHealth = label("Health: 100%",  Theme.ACCENT_GREEN,  Theme.FONT_BODY);
        lblHarvest    = label("Harvests: 0",   Theme.ACCENT_YELLOW, Theme.FONT_BODY);
        lblYield = label("Yield: 0 kg", Theme.ACCENT_YELLOW, Theme.FONT_BODY);
        cropStats.add(lblCropGrowth); cropStats.add(lblCropHealth);
        cropStats.add(lblHarvest);    cropStats.add(lblYield);
        cropCard.add(cropStats, BorderLayout.SOUTH);
        col.add(cropCard);
        col.add(Box.createVerticalStrut(8));

        // Orbital clock
        JPanel orbitCard = card("🛸 ORBITAL LIGHT CYCLE");
        orbitalClock = new OrbitalClockPanel();
        orbitalClock.setAlignmentX(Component.CENTER_ALIGNMENT);
        JPanel oc = new JPanel(new BorderLayout());
        oc.setOpaque(false);
        oc.add(orbitalClock, BorderLayout.CENTER);
        lblOrbitPhase = label("Phase: Sunlit  |  Light: 80%", Theme.ACCENT_YELLOW, Theme.FONT_SMALL);
        oc.add(lblOrbitPhase, BorderLayout.SOUTH);
        orbitCard.add(oc, BorderLayout.CENTER);
        col.add(orbitCard);
        col.add(Box.createVerticalStrut(8));

        // Temp & light row
        JPanel env = card("🌡️ ENVIRONMENT");
        JPanel envGrid = new JPanel(new GridLayout(2, 1, 0, 6));
        envGrid.setOpaque(false);
        lblTemp       = label("Temperature: 22.0°C  ✓", Theme.ACCENT_GREEN, Theme.FONT_BODY);
        lblLightLevel = label("Light Intensity: 80%",   Theme.ACCENT_YELLOW, Theme.FONT_BODY);
        envGrid.add(lblTemp); envGrid.add(lblLightLevel);
        env.add(envGrid, BorderLayout.CENTER);
        col.add(env);

        return col;
    }

    // ── RIGHT: System devices + alerts + event log ───────────────────────────
    private JPanel buildRightColumn() {
        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setOpaque(false);

        // System devices
        JPanel devCard = card("⚙️ SYSTEM DEVICES");
        JPanel devGrid = new JPanel(new GridLayout(3, 1, 0, 8));
        devGrid.setOpaque(false);

        gaugePump     = new GaugePanel("PUMP",     "%", false);
        gaugeRecycler = new GaugePanel("RECYCLER", "%", false);
        gaugeLight    = new GaugePanel("LIGHTS",   "%", false);
        gaugePump.setPreferredSize(new Dimension(0, 40));
        gaugeRecycler.setPreferredSize(new Dimension(0, 40));
        gaugeLight.setPreferredSize(new Dimension(0, 40));

        btnRepairPump     = ctrlButton("🔧 Repair Pump",     Theme.ACCENT_ORANGE);
        btnRepairRecycler = ctrlButton("🔧 Repair Recycler", Theme.ACCENT_ORANGE);
        btnRepairLight    = ctrlButton("🔧 Repair Lights",   Theme.ACCENT_ORANGE);
        btnRepairPump.addActionListener(e     -> sim.repairPump());
        btnRepairRecycler.addActionListener(e -> sim.repairRecycler());
        btnRepairLight.addActionListener(e    -> sim.repairLight());

        devGrid.add(makeDeviceRow(gaugePump,     btnRepairPump));
        devGrid.add(makeDeviceRow(gaugeRecycler, btnRepairRecycler));
        devGrid.add(makeDeviceRow(gaugeLight,    btnRepairLight));
        devCard.add(devGrid, BorderLayout.CENTER);
        col.add(devCard);
        col.add(Box.createVerticalStrut(8));

        // Battery
        JPanel batCard = card("🔋 POWER RESERVE");
        gaugeBattery = new GaugePanel("BATTERY", "%", false);
        gaugeBattery.setPreferredSize(new Dimension(0, 40));
        batCard.add(gaugeBattery, BorderLayout.CENTER);
        col.add(batCard);
        col.add(Box.createVerticalStrut(8));

        // Alert system
        JPanel alertCard = card("🚨 LIFE SUPPORT MONITOR");
        alertCard.setPreferredSize(new Dimension(0, 160));
        JPanel alertList = new JPanel();
        alertList.setLayout(new BoxLayout(alertList, BoxLayout.Y_AXIS));
        alertList.setOpaque(false);
        // placeholder
        alertList.setName("ALERTLIST");
        JScrollPane alertScroll = new JScrollPane(alertList);
        alertScroll.setBorder(null);
        alertScroll.setOpaque(false);
        alertScroll.getViewport().setOpaque(false);
        alertCard.add(alertScroll, BorderLayout.CENTER);
        alertCard.setName("ALERTCARD");
        col.add(alertCard);
        col.add(Box.createVerticalStrut(8));

        // Event log
        JPanel logCard = card("📜 MISSION LOG");
        eventLog = new JTextArea();
        eventLog.setEditable(false);
        eventLog.setFont(new Font("Consolas", Font.PLAIN, 11));
        eventLog.setForeground(Theme.TEXT_SECONDARY);
        eventLog.setBackground(Theme.GAUGE_BG);
        eventLog.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JScrollPane logScroll = new JScrollPane(eventLog);
        logScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        logCard.add(logScroll, BorderLayout.CENTER);
        col.add(logCard);

        return col;
    }

    private JPanel makeDeviceRow(GaugePanel gauge, JButton repairBtn) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        row.add(gauge, BorderLayout.CENTER);
        repairBtn.setPreferredSize(new Dimension(140, 28));
        row.add(repairBtn, BorderLayout.EAST);
        return row;
    }

    // ── Bottom bar ────────────────────────────────────────────────────────────
    private JPanel buildBottomBar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        p.setOpaque(false);

        JButton btnBack = ctrlButton("← New Mission", Theme.TEXT_SECONDARY);
        btnBack.addActionListener(e -> {
            simTimer.stop();
            new MissionDesignScreen().setVisible(true);
            dispose();
        });
        p.add(btnBack);

        JLabel info = label(
            "Crop: " + cfg.cropType.icon + " " + cfg.cropType.displayName +
            "  |  Plants: " + cfg.cropCount +
            "  |  Automation: " + cfg.automationLevel + "%",
            Theme.TEXT_SECONDARY, Theme.FONT_SMALL
        );
        p.add(info);
        return p;
    }

    // ── Simulation loop ───────────────────────────────────────────────────────
    private void startSimulation() {
        simTimer = new Timer(100, e -> {
            sim.tick();
            sparkTick++;
            updateUI();
        });
        simTimer.start();
    }

    private void updateUI() {
        // Gauges
        gaugeWater.setValue(sim.water);
        gaugeNutrients.setValue(sim.nutrients);
        gaugeO2.setValue(sim.oxygen);
        gaugeCO2.setValue(sim.co2);
        gaugeBattery.setValue(sim.batteryLevel);
        gaugePump.setValue(sim.pumpFailed ? 0 : sim.pumpHealth);
        gaugeRecycler.setValue(sim.recyclerFailed ? 0 : sim.airRecyclerHealth);
        gaugeLight.setValue(sim.lightFailed ? 0 : sim.lightSystemHealth);

        // Color overrides for abnormal states
        gaugeO2.setValue(sim.oxygen);
        if (sim.oxygen > 0.85) gaugeO2.setBarColor(Theme.ACCENT_RED);
        else gaugeO2.setBarColor(Theme.statusColor(sim.oxygen));

        gaugePump.setBarColor(sim.pumpFailed ? Theme.ACCENT_RED : Theme.statusColor(sim.pumpHealth));
        gaugeRecycler.setBarColor(sim.recyclerFailed ? Theme.ACCENT_RED : Theme.statusColor(sim.airRecyclerHealth));
        gaugeLight.setBarColor(sim.lightFailed ? Theme.ACCENT_RED : Theme.statusColor(sim.lightSystemHealth));

        // Sparklines (every 5 ticks)
        if (sparkTick % 5 == 0) {
            sparkWater.addValue(sim.water);
            sparkO2.addValue(sim.oxygen);
            sparkCO2.addValue(sim.co2);
            sparkTemp.addValue(sim.temperature / 50.0);
        }

        // Text labels
        Color tempColor = (sim.temperature < 15 || sim.temperature > 30) ? Theme.ACCENT_RED :
                          (sim.temperature < 18 || sim.temperature > 26) ? Theme.ACCENT_YELLOW : Theme.ACCENT_GREEN;
        lblTemp.setForeground(tempColor);
        lblTemp.setText(String.format("Temperature: %.1f°C  %s", sim.temperature,
            sim.temperature < 15 ? "❄ TOO COLD" : sim.temperature > 30 ? "🔥 TOO HOT" : "✓ OK"));
        lblLightLevel.setText(String.format("Light Intensity: %.0f%%  %s", sim.lightLevel * 100,
            sim.isInSunlight ? "☀ Solar" : "🔋 Battery-lit"));
        lblLightLevel.setForeground(sim.lightLevel < 0.3 ? Theme.ACCENT_RED : Theme.ACCENT_YELLOW);

        lblCropGrowth.setText(String.format("Growth: %.0f%%", sim.cropGrowth * 100));
        lblCropHealth.setText(String.format("Health: %.0f%%", sim.cropHealth * 100));
        lblCropHealth.setForeground(Theme.statusColor(sim.cropHealth));
        lblHarvest.setText("Harvests: " + sim.harvestCount);
        lblYield.setText(String.format("Total Yield: %.1f kg", sim.totalYield));

        orbitalClock.update(sim.orbitAngle, sim.isInSunlight, sim.missionDays);
        lblOrbitPhase.setText(String.format("Phase: %s  |  Light: %.0f%%  |  Battery: %.0f%%",
            sim.isInSunlight ? "☀ Sunlit" : "🌑 Eclipse", sim.lightLevel * 100, sim.batteryLevel * 100));

        cropVisual.update(sim.cropGrowth, sim.cropHealth, sim.lightLevel, cfg.cropType, sim.harvestCount , sim.cropAlive);

        // Alerts
        List<AlertSystem.Alert> alerts = AlertSystem.evaluate(sim);
        AlertSystem.AlertLevel overall = AlertSystem.overallLevel(alerts);

        String statusText = switch (overall) {
            case GREEN  -> "⬢ ALL SYSTEMS NOMINAL";
            case YELLOW -> "⚠ DEGRADED SYSTEMS";
            case RED    -> "🚨 LIFE SUPPORT RISK";
        };
        lblMissionStatus.setText(statusText);
        lblMissionStatus.setForeground(Theme.alertColor(overall));

        updateAlertPanel(alerts);
        updateEventLog();

        // Flash repair buttons when device is failed
        btnRepairPump.setBackground(sim.pumpFailed ? Theme.ACCENT_RED : Theme.BG_CARD);
        btnRepairRecycler.setBackground(sim.recyclerFailed ? Theme.ACCENT_RED : Theme.BG_CARD);
        btnRepairLight.setBackground(sim.lightFailed ? Theme.ACCENT_RED : Theme.BG_CARD);
    }

    private void updateAlertPanel(List<AlertSystem.Alert> alerts) {
        // Find the ALERTCARD
        findAndUpdateAlerts(getContentPane(), alerts);
    }

    private void findAndUpdateAlerts(Container parent, List<AlertSystem.Alert> alerts) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JPanel jp && "ALERTCARD".equals(jp.getName())) {
                // find ALERTLIST inside
                findAndFillAlertList(jp, alerts);
                return;
            }
            if (c instanceof Container ct) findAndUpdateAlerts(ct, alerts);
        }
    }

    private void findAndFillAlertList(Container parent, List<AlertSystem.Alert> alerts) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JScrollPane sp && sp.getViewport().getView() instanceof JPanel list
                    && "ALERTLIST".equals(list.getName())) {
                list.removeAll();
                int shown = Math.min(alerts.size(), 5);
                for (int i = 0; i < shown; i++) {
                    AlertSystem.Alert a = alerts.get(i);
                    JLabel lbl = new JLabel("● " + a.message());
                    lbl.setFont(Theme.FONT_SMALL);
                    lbl.setForeground(Theme.alertColor(a.level()));
                    lbl.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
                    list.add(lbl);
                }
                list.revalidate();
                list.repaint();
                return;
            }
            if (c instanceof Container ct) findAndFillAlertList(ct, alerts);
        }
    }

    private void updateEventLog() {
        List<String> logs = sim.getEventLog();
        if (logs.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        for (int i = logs.size() - 1; i >= Math.max(0, logs.size() - 20); i--) {
            sb.append(logs.get(i)).append("\n");
        }
        String txt = sb.toString();
        if (!eventLog.getText().equals(txt)) {
            eventLog.setText(txt);
            eventLog.setCaretPosition(0);
        }
        sim.clearOldLogs();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(Theme.BG_PANEL);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        JLabel t = new JLabel(title);
        t.setFont(Theme.FONT_HEADER);
        t.setForeground(Theme.ACCENT_BLUE);
        p.add(t, BorderLayout.NORTH);
        return p;
    }

    private JLabel label(String text, Color fg, Font font) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(fg);
        return l;
    }

    private JButton ctrlButton(String text, Color accent) {
        JButton b = new JButton(text);
        b.setFont(Theme.FONT_SMALL);
        b.setBackground(Theme.BG_CARD);
        b.setForeground(accent);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(accent.darker()),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}
