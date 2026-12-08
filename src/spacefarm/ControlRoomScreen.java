package spacefarm;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.*;

public class ControlRoomScreen extends JFrame {
    private static final int FRAME_MS = 100;            // one simulation tick per frame at 1×
    private static final int[] SPEEDS = { 1, 2, 4 };

    private final MissionConfig cfg;
    private final SimulationEngine sim;

    // Gauges
    private GaugePanel gaugeWater, gaugeNutrients, gaugeO2, gaugeCO2,
                       gaugeBattery, gaugePump, gaugeRecycler, gaugeLight;

    // Sparklines
    private SparklinePanel sparkWater, sparkO2, sparkCO2, sparkTemp;
    private long lastSparkTick = -5;

    // Status labels
    private JLabel lblTemp, lblLightLevel, lblO2Tank, lblCropGrowth, lblCropHealth;
    private JLabel lblMissionStatus, lblOrbitPhase, lblHarvest, lblYield, lblDay;
    private ProgressBar missionProgress;

    // Alerts + log
    private JPanel alertList;
    private JTextArea eventLog;

    // Visuals
    private OrbitalClockPanel orbitalClock;
    private CropVisualPanel   cropVisual;

    // Buttons whose look changes with state
    private UiKit.FlatButton btnRepairPump, btnRepairRecycler, btnRepairLight;
    private UiKit.FlatButton btnPause;
    private final UiKit.FlatButton[] speedButtons = new UiKit.FlatButton[SPEEDS.length];

    // Loop state
    private Timer simTimer;
    private boolean paused = false;
    private int speed = 1;
    private boolean resultShown = false;

    public ControlRoomScreen(MissionConfig cfg) {
        this.cfg = cfg;
        this.sim = new SimulationEngine(cfg);
        setTitle("SPACE FARM — Control Room  |  " + cfg.cropType.displayName + " × " + cfg.cropCount);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        UiKit.fitToScreen(this, 1360, 880);
        getContentPane().setBackground(Theme.BG_DARK);
        buildUI();
        bindKeys();
        startSimulation();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBackground(Theme.BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        setContentPane(root);

        root.add(buildTopBar(),                         BorderLayout.NORTH);
        root.add(UiKit.fitOrScroll(buildMainArea()),    BorderLayout.CENTER);
        root.add(buildBottomBar(),                      BorderLayout.SOUTH);
    }

    // ── Top bar: status, mission progress, pause/speed ───────────────────────
    private JPanel buildTopBar() {
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));

        lblMissionStatus = label("ALL SYSTEMS NOMINAL", Theme.ACCENT_GREEN, Theme.FONT_TITLE.deriveFont(20f));
        lblMissionStatus.setIcon(Icons.of(Icons.Glyph.HEX, Theme.ACCENT_GREEN, 20));
        lblMissionStatus.setIconTextGap(8);
        p.add(lblMissionStatus, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        lblDay = label("", Theme.TEXT_PRIMARY, Theme.FONT_VALUE);
        lblDay.setHorizontalAlignment(SwingConstants.RIGHT);
        // Fixed width so the bar next to it doesn't jump around as the text changes
        lblDay.setPreferredSize(new Dimension(
            lblDay.getFontMetrics(Theme.FONT_VALUE).stringWidth("Day 40.0 / 40  COMPLETE") + 4, 24));
        missionProgress = new ProgressBar();
        right.add(lblDay);
        right.add(missionProgress);
        right.add(Box.createHorizontalStrut(10));

        btnPause = ctrlButton("Pause", Icons.Glyph.PAUSE, Theme.ACCENT_BLUE);
        btnPause.setToolTipText("Pause / resume (Space)");
        btnPause.addActionListener(e -> setPaused(!paused));
        right.add(btnPause);

        for (int i = 0; i < SPEEDS.length; i++) {
            int s = SPEEDS[i];
            UiKit.FlatButton b = new UiKit.FlatButton(s + "×", null, Theme.ACCENT_BLUE);
            b.setFont(Theme.FONT_VALUE);
            b.setBorder(BorderFactory.createEmptyBorder(7, 11, 7, 11));
            b.setToolTipText("Simulation speed " + s + "× (key " + (i + 1) + ")");
            b.addActionListener(e -> setSpeed(s));
            speedButtons[i] = b;
            right.add(b);
        }
        p.add(right, BorderLayout.EAST);
        setSpeed(1);
        return p;
    }

    // ── Main area: 3 columns ─────────────────────────────────────────────────
    private JPanel buildMainArea() {
        JPanel p = new JPanel(new GridLayout(1, 3, 10, 0));
        p.setOpaque(false);
        p.add(buildLeftColumn());
        p.add(buildCenterColumn());
        p.add(buildRightColumn());
        return p;
    }

    // ── LEFT: Resource gauges + controls + sparklines ────────────────────────
    private JPanel buildLeftColumn() {
        JPanel col = column();

        JPanel gaugeRow = card("RESOURCE LEVELS", Icons.Glyph.BARS);
        JPanel gauges = new JPanel(new GridLayout(1, 4, 6, 0));
        gauges.setOpaque(false);
        gaugeWater     = new GaugePanel("WATER",     "", true);
        gaugeNutrients = new GaugePanel("NUTRIENTS", "", true);
        gaugeO2        = new GaugePanel("O₂",        "", true);
        gaugeCO2       = new GaugePanel("CO₂",       "", true);
        gaugeWater.setFormatter(Units::water);
        gaugeNutrients.setFormatter(Units::nutrients);
        gaugeO2.setFormatter(Units::o2);
        gaugeCO2.setFormatter(Units::co2);
        gaugeWater.setToolTipText("Hydroponic reservoir (200 L tank)");
        gaugeNutrients.setToolTipText("Nutrient strength as electrical conductivity (EC). Lettuce likes ~1–2 mS/cm");
        gaugeO2.setToolTipText("Cabin oxygen. Earth air is 21%. Above ~25% = fire risk");
        gaugeCO2.setToolTipText("Cabin CO₂ in parts per million. Earth air is ~420 ppm");
        gauges.add(gaugeWater); gauges.add(gaugeNutrients);
        gauges.add(gaugeO2);    gauges.add(gaugeCO2);
        gaugeRow.add(gauges, BorderLayout.CENTER);
        col.add(gaugeRow);
        col.add(Box.createVerticalStrut(8));

        JPanel ctrl = card("MANUAL CONTROLS", Icons.Glyph.WRENCH);
        JPanel btns = new JPanel(new GridLayout(3, 2, 8, 8));
        btns.setOpaque(false);
        btns.add(action("Refill Water",   Icons.Glyph.DROP,    Theme.ACCENT_BLUE,   sim::manualRefillWater,
                        "Add 40 L to the reservoir"));
        btns.add(action("Dose Nutrients", Icons.Glyph.FLASK,   Theme.ACCENT_PURPLE, sim::manualRefillNutrients,
                        "Add nutrient concentrate"));
        btns.add(action("Collect O₂",     Icons.Glyph.BUBBLES, Theme.ACCENT_GREEN,  sim::collectOxygen,
                        "Store excess cabin O₂ in the reserve tanks"));
        btns.add(action("Make O₂",        Icons.Glyph.BOLT,    Theme.ACCENT_GREEN,  sim::makeOxygen,
                        "Electrolysis: split water into O₂ (uses water and battery)"));
        btns.add(action("Vent CO₂",       Icons.Glyph.WIND,    Theme.ACCENT_ORANGE, sim::ventCO2,
                        "Dump CO₂-rich air overboard"));
        ctrl.add(btns, BorderLayout.CENTER);
        col.add(ctrl);
        col.add(Box.createVerticalStrut(8));

        JPanel sparks = card("TELEMETRY", Icons.Glyph.CHART);
        JPanel sg = new JPanel(new GridLayout(4, 1, 0, 4));
        sg.setOpaque(false);
        sparkWater = new SparklinePanel("H₂O",  Theme.ACCENT_BLUE);
        sparkO2    = new SparklinePanel("O₂",   Theme.ACCENT_GREEN);
        sparkCO2   = new SparklinePanel("CO₂",  Theme.ACCENT_ORANGE);
        sparkTemp  = new SparklinePanel("TEMP", Theme.ACCENT_YELLOW);
        sparkWater.setFormatter(Units::water);
        sparkO2.setFormatter(Units::o2);
        sparkCO2.setFormatter(Units::co2);
        sparkTemp.setFormatter(v -> String.format("%.1f°C", v * 50));
        sg.add(sparkWater); sg.add(sparkO2); sg.add(sparkCO2); sg.add(sparkTemp);
        sparks.add(sg, BorderLayout.CENTER);
        col.add(sparks);
        return col;
    }

    // ── CENTER: Crop visual + orbit clock + environment ──────────────────────
    private JPanel buildCenterColumn() {
        JPanel col = column();

        JPanel cropCard = card("HYDROPONIC MODULE", Icons.Glyph.SPROUT);
        cropVisual = new CropVisualPanel();
        cropCard.add(cropVisual, BorderLayout.CENTER);
        JPanel cropStats = new JPanel(new GridLayout(2, 2, 6, 4));
        cropStats.setOpaque(false);
        lblCropGrowth = label("Growth: 0%",        Theme.ACCENT_PURPLE, Theme.FONT_BODY);
        lblCropHealth = label("Health: 100%",      Theme.ACCENT_GREEN,  Theme.FONT_BODY);
        lblHarvest    = label("Harvests: 0",       Theme.ACCENT_YELLOW, Theme.FONT_BODY);
        lblYield      = label("Total Yield: 0 kg", Theme.ACCENT_YELLOW, Theme.FONT_BODY);
        cropStats.add(lblCropGrowth); cropStats.add(lblCropHealth);
        cropStats.add(lblHarvest);    cropStats.add(lblYield);
        cropCard.add(cropStats, BorderLayout.SOUTH);
        col.add(cropCard);
        col.add(Box.createVerticalStrut(8));

        JPanel orbitCard = card("ORBITAL LIGHT CYCLE", Icons.Glyph.ORBIT);
        orbitalClock = new OrbitalClockPanel();
        JPanel oc = new JPanel(new BorderLayout());
        oc.setOpaque(false);
        oc.add(orbitalClock, BorderLayout.CENTER);
        lblOrbitPhase = label(" ", Theme.ACCENT_YELLOW, Theme.FONT_SMALL);
        lblOrbitPhase.setHorizontalAlignment(SwingConstants.CENTER);
        oc.add(lblOrbitPhase, BorderLayout.SOUTH);
        orbitCard.add(oc, BorderLayout.CENTER);
        col.add(orbitCard);
        col.add(Box.createVerticalStrut(8));

        JPanel env = card("ENVIRONMENT", Icons.Glyph.THERMOMETER);
        JPanel envGrid = new JPanel(new GridLayout(3, 1, 0, 6));
        envGrid.setOpaque(false);
        lblTemp       = label(" ", Theme.ACCENT_GREEN,  Theme.FONT_BODY);
        lblLightLevel = label(" ", Theme.ACCENT_YELLOW, Theme.FONT_BODY);
        lblO2Tank     = label(" ", Theme.ACCENT_BLUE,   Theme.FONT_BODY);
        lblLightLevel.setToolTipText("PPFD: light usable for photosynthesis. Leafy greens like ~200–400");
        envGrid.add(lblTemp); envGrid.add(lblLightLevel); envGrid.add(lblO2Tank);
        env.add(envGrid, BorderLayout.CENTER);
        col.add(env);
        return col;
    }

    // ── RIGHT: Devices, battery, alerts, log ─────────────────────────────────
    private JPanel buildRightColumn() {
        JPanel col = column();

        JPanel devCard = card("SYSTEM DEVICES", Icons.Glyph.GEAR);
        JPanel devGrid = new JPanel(new GridLayout(3, 1, 0, 8));
        devGrid.setOpaque(false);
        gaugePump     = deviceGauge("PUMP");
        gaugeRecycler = deviceGauge("RECYCLER");
        gaugeLight    = deviceGauge("LIGHTS");
        btnRepairPump     = ctrlButton("Repair Pump",     Icons.Glyph.WRENCH, Theme.ACCENT_ORANGE);
        btnRepairRecycler = ctrlButton("Repair Recycler", Icons.Glyph.WRENCH, Theme.ACCENT_ORANGE);
        btnRepairLight    = ctrlButton("Repair Lights",   Icons.Glyph.WRENCH, Theme.ACCENT_ORANGE);
        btnRepairPump.addActionListener(e     -> act(sim::repairPump));
        btnRepairRecycler.addActionListener(e -> act(sim::repairRecycler));
        btnRepairLight.addActionListener(e    -> act(sim::repairLight));
        devGrid.add(deviceRow(gaugePump,     btnRepairPump));
        devGrid.add(deviceRow(gaugeRecycler, btnRepairRecycler));
        devGrid.add(deviceRow(gaugeLight,    btnRepairLight));
        devCard.add(devGrid, BorderLayout.CENTER);
        col.add(devCard);
        col.add(Box.createVerticalStrut(8));

        JPanel batCard = card("POWER RESERVE", Icons.Glyph.BATTERY);
        gaugeBattery = deviceGauge("BATTERY");
        gaugeBattery.setFormatter(v -> Units.battery(v) + " / " + (int) Units.BATTERY_KWH + " kWh");
        batCard.add(gaugeBattery, BorderLayout.CENTER);
        col.add(batCard);
        col.add(Box.createVerticalStrut(8));

        JPanel alertCard = card("LIFE SUPPORT MONITOR", Icons.Glyph.ALERT);
        alertCard.setPreferredSize(new Dimension(0, 170));
        alertList = new JPanel();
        alertList.setLayout(new BoxLayout(alertList, BoxLayout.Y_AXIS));
        alertList.setOpaque(false);
        JScrollPane alertScroll = UiKit.scroll(alertList);
        alertScroll.setBorder(null);
        alertScroll.setOpaque(false);
        alertScroll.getViewport().setOpaque(false);
        alertCard.add(alertScroll, BorderLayout.CENTER);
        col.add(alertCard);
        col.add(Box.createVerticalStrut(8));

        JPanel logCard = card("MISSION LOG", Icons.Glyph.LOG);
        eventLog = new JTextArea(5, 20);
        eventLog.setEditable(false);
        eventLog.setFont(Theme.FONT_MONO);
        eventLog.setForeground(Theme.TEXT_PRIMARY);
        eventLog.setBackground(Theme.GAUGE_BG);
        eventLog.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        eventLog.setLineWrap(true);
        eventLog.setWrapStyleWord(true);
        logCard.add(UiKit.scroll(eventLog), BorderLayout.CENTER);
        col.add(logCard);
        return col;
    }

    private GaugePanel deviceGauge(String name) {
        GaugePanel g = new GaugePanel(name, "%", false);
        g.setPreferredSize(new Dimension(0, 42));
        return g;
    }

    private JPanel deviceRow(GaugePanel gauge, JButton repairBtn) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.add(gauge, BorderLayout.CENTER);
        repairBtn.setPreferredSize(new Dimension(150, 34));
        JPanel btnWrap = new JPanel(new GridBagLayout());
        btnWrap.setOpaque(false);
        btnWrap.add(repairBtn);
        row.add(btnWrap, BorderLayout.EAST);
        return row;
    }

    // ── Bottom bar ───────────────────────────────────────────────────────────
    private JPanel buildBottomBar() {
        JButton btnBack = ctrlButton("New Mission", Icons.Glyph.ARROW_LEFT, Theme.TEXT_SECONDARY);
        btnBack.addActionListener(e -> openMissionDesign());
        JLabel info = label(
            "Crop: " + cfg.cropType.displayName +
            "  |  Plants: " + cfg.cropCount +
            "  |  Automation: " + cfg.automationLevel + "%" +
            "  |  Mission: " + cfg.missionDays + " days",
            Theme.TEXT_SECONDARY, Theme.FONT_BODY);
        info.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));   // shortens with "…" if narrow

        JButton btnHelp = ctrlButton("How to Play", Icons.Glyph.HELP, Theme.ACCENT_BLUE);
        btnHelp.addActionListener(e -> {
            boolean wasPaused = paused;
            setPaused(true);                     // pause while reading
            GuideDialog.show(this);
            if (!wasPaused) setPaused(false);
        });

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        bar.add(btnBack, BorderLayout.WEST);
        bar.add(info, BorderLayout.CENTER);
        bar.add(btnHelp, BorderLayout.EAST);
        return bar;
    }

    // ── Keyboard: Space = pause, 1/2/3 = speed ───────────────────────────────
    private void bindKeys() {
        JRootPane rp = getRootPane();
        InputMap im = rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = rp.getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "pause");
        am.put("pause", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { setPaused(!paused); }
        });
        for (int i = 0; i < SPEEDS.length; i++) {
            int s = SPEEDS[i];
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, 0), "speed" + s);
            am.put("speed" + s, new AbstractAction() {
                public void actionPerformed(ActionEvent e) { setSpeed(s); }
            });
        }
    }

    private void setPaused(boolean p) {
        if (sim.isMissionOver()) p = true;
        paused = p;
        btnPause.setText(p ? "Resume" : "Pause");
        btnPause.setIcon(Icons.of(p ? Icons.Glyph.PLAY : Icons.Glyph.PAUSE, Theme.ACCENT_BLUE, 15));
        btnPause.setSelected(p);
        updateDayLabel();
    }

    private void setSpeed(int s) {
        speed = s;
        for (int i = 0; i < SPEEDS.length; i++) speedButtons[i].setSelected(SPEEDS[i] == s);
    }

    // ── Simulation loop ──────────────────────────────────────────────────────
    private void startSimulation() {
        updateUI();
        simTimer = new Timer(FRAME_MS, e -> {
            if (!paused) {
                for (int i = 0; i < speed && !sim.isMissionOver(); i++) sim.tick();
                updateUI();
            }
            if (sim.isMissionOver() && !resultShown) {
                resultShown = true;
                setPaused(true);
                SwingUtilities.invokeLater(this::showResult);
            }
        });
        simTimer.start();
    }

    private void showResult() {
        switch (MissionResultDialog.show(this, sim, cfg)) {
            case RETRY -> {
                simTimer.stop();
                new ControlRoomScreen(cfg).setVisible(true);
                dispose();
            }
            case NEW_MISSION -> openMissionDesign();
            case CLOSE -> { /* stay and look at the final state */ }
        }
    }

    private void openMissionDesign() {
        simTimer.stop();
        new MissionDesignScreen().setVisible(true);
        dispose();
    }

    /** Run a player action and refresh at once (so it responds even while paused). */
    private void act(Runnable action) {
        action.run();
        updateUI();
    }

    private void updateUI() {
        // Gauges (bar = fraction of capacity, text = real units)
        gaugeWater.setValue(sim.water);
        gaugeNutrients.setValue(sim.nutrients);
        gaugeO2.setValue(sim.oxygen);
        gaugeCO2.setValue(sim.co2);
        gaugeBattery.setValue(sim.batteryLevel);
        gaugePump.setValue(sim.pumpFailed ? 0 : sim.pumpHealth);
        gaugeRecycler.setValue(sim.recyclerFailed ? 0 : sim.airRecyclerHealth);
        gaugeLight.setValue(sim.lightFailed ? 0 : sim.lightSystemHealth);

        // O₂ and CO₂ are bad when too high as well as too low
        gaugeO2.setBarColor(band(sim.oxygen, 0.15, 0.30, 0.80, 0.85));
        gaugeCO2.setBarColor(band(sim.co2, 0.04, 0.18, 0.55, 0.75));
        gaugePump.setBarColor(sim.pumpFailed ? Theme.ACCENT_RED : Theme.statusColor(sim.pumpHealth));
        gaugeRecycler.setBarColor(sim.recyclerFailed ? Theme.ACCENT_RED : Theme.statusColor(sim.airRecyclerHealth));
        gaugeLight.setBarColor(sim.lightFailed ? Theme.ACCENT_RED : Theme.statusColor(sim.lightSystemHealth));

        // Sparklines: one sample every 5 simulation ticks
        if (sim.missionTick - lastSparkTick >= 5) {
            lastSparkTick = sim.missionTick;
            sparkWater.addValue(sim.water);
            sparkO2.addValue(sim.oxygen);
            sparkCO2.addValue(sim.co2);
            sparkTemp.addValue(sim.temperature / 50.0);
        }

        // Environment
        double t = sim.temperature;
        lblTemp.setForeground((t < 15 || t > 30) ? Theme.ACCENT_RED
                            : (t < 18 || t > 27) ? Theme.ACCENT_YELLOW : Theme.ACCENT_GREEN);
        lblTemp.setText(String.format("Temperature: %.1f°C  %s", t,
            t < 15 ? "TOO COLD" : t > 30 ? "TOO HOT" : t < 18 ? "COOL" : t > 27 ? "WARM" : "OK"));
        lblLightLevel.setText("Light: " + Units.light(sim.lightLevel) + "  "
            + (sim.isInSunlight ? "Solar" : sim.batteryLevel > 0.05 ? "Battery" : "BATTERY FLAT"));
        lblLightLevel.setForeground(sim.lightLevel < 0.2 ? Theme.ACCENT_RED : Theme.ACCENT_YELLOW);
        lblO2Tank.setText("O₂ Reserve: " + Units.o2Tank(sim.oxygenReserve) + " / " + (int) Units.O2_TANK_KG + " kg"
            + (sim.oxygen < 0.25 && sim.oxygenReserve > 0 ? "  RELEASING" : ""));
        lblO2Tank.setForeground(sim.oxygenReserve < 0.1 ? Theme.ACCENT_RED : Theme.ACCENT_BLUE);

        // Crop
        lblCropGrowth.setText(String.format("Growth: %.0f%%", sim.cropGrowth * 100));
        lblCropHealth.setText(String.format("Health: %.0f%%", sim.cropHealth * 100));
        lblCropHealth.setForeground(Theme.statusColor(sim.cropHealth));
        lblHarvest.setText("Harvests: " + sim.harvestCount);
        lblYield.setText(String.format("Total Yield: %.1f kg", sim.totalYield));
        cropVisual.update(sim.cropGrowth, sim.cropHealth, sim.lightLevel, cfg.cropType, sim.harvestCount, sim.cropAlive);

        // Orbit
        orbitalClock.update(sim.orbitAngle, sim.isInSunlight, sim.missionDays);
        lblOrbitPhase.setText("Phase: " + (sim.isInSunlight ? "Sunlit" : "Eclipse")
            + "  |  Battery: " + Units.battery(sim.batteryLevel));

        // Mission progress
        missionProgress.setValue(sim.missionDays / cfg.missionDays);
        updateDayLabel();

        // Alerts
        List<AlertSystem.Alert> alerts = AlertSystem.evaluate(sim);
        AlertSystem.AlertLevel overall = AlertSystem.overallLevel(alerts);
        lblMissionStatus.setText(switch (overall) {
            case GREEN  -> "ALL SYSTEMS NOMINAL";
            case YELLOW -> "DEGRADED SYSTEMS";
            case RED    -> "LIFE SUPPORT RISK";
        });
        lblMissionStatus.setForeground(Theme.alertColor(overall));
        lblMissionStatus.setIcon(Icons.of(overall == AlertSystem.AlertLevel.GREEN ? Icons.Glyph.HEX : Icons.Glyph.ALERT,
                                          Theme.alertColor(overall), 20));
        fillAlertList(alerts);
        updateEventLog();

        btnRepairPump.setAlert(sim.pumpFailed);
        btnRepairRecycler.setAlert(sim.recyclerFailed);
        btnRepairLight.setAlert(sim.lightFailed);
    }

    private void updateDayLabel() {
        String state = sim.missionComplete ? "  COMPLETE" : !sim.cropAlive ? "  FAILED" : paused ? "  PAUSED" : "";
        lblDay.setText(String.format("Day %.1f / %d%s", Math.min(sim.missionDays, cfg.missionDays),
                                     cfg.missionDays, state));
    }

    /** Colour for a value that is bad at both ends: red / yellow / green / yellow / red. */
    private static Color band(double v, double redLow, double yellowLow, double yellowHigh, double redHigh) {
        if (v < redLow || v > redHigh) return Theme.ACCENT_RED;
        if (v < yellowLow || v > yellowHigh) return Theme.ACCENT_YELLOW;
        return Theme.ACCENT_GREEN;
    }

    /** Reuse alert labels; only re-layout when the number of alerts changes. */
    private void fillAlertList(List<AlertSystem.Alert> alerts) {
        int shown = Math.min(alerts.size(), 6);
        boolean relayout = alertList.getComponentCount() != shown;
        while (alertList.getComponentCount() < shown) {
            JLabel lbl = new JLabel();
            lbl.setFont(Theme.FONT_BODY);
            lbl.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            alertList.add(lbl);
        }
        while (alertList.getComponentCount() > shown) alertList.remove(alertList.getComponentCount() - 1);
        for (int i = 0; i < shown; i++) {
            AlertSystem.Alert a = alerts.get(i);
            JLabel lbl = (JLabel) alertList.getComponent(i);
            lbl.setText("● " + a.message());
            lbl.setForeground(Theme.alertColor(a.level()));
        }
        if (relayout) {
            alertList.revalidate();
            alertList.repaint();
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

    // ── Helpers ──────────────────────────────────────────────────────────────
    private static JPanel column() {
        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setOpaque(false);
        return col;
    }

    private JPanel card(String title, Icons.Glyph glyph) {
        return new UiKit.Card(title, glyph, 8);
    }

    private JLabel label(String text, Color fg, Font font) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(fg);
        return l;
    }

    private UiKit.FlatButton ctrlButton(String text, Icons.Glyph glyph, Color accent) {
        UiKit.FlatButton b = new UiKit.FlatButton(text, Icons.of(glyph, accent, 15), accent);
        b.setFont(Theme.FONT_BODY);
        return b;
    }

    private UiKit.FlatButton action(String text, Icons.Glyph glyph, Color accent, Runnable what, String tip) {
        UiKit.FlatButton b = ctrlButton(text, glyph, accent);
        b.setToolTipText(tip);
        b.addActionListener(e -> act(what));
        return b;
    }

    /** Thin bar showing how far through the mission we are. */
    private static class ProgressBar extends JComponent {
        private double value;
        ProgressBar() { setPreferredSize(new Dimension(140, 10)); }
        void setValue(double v) { value = Math.max(0, Math.min(1, v)); repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1, h = getHeight() - 1;
            g2.setColor(Theme.GAUGE_BG);
            g2.fillRoundRect(0, 0, w, h, h, h);
            g2.setColor(Theme.BORDER);
            g2.drawRoundRect(0, 0, w, h, h, h);
            g2.setColor(Theme.ACCENT_BLUE);
            g2.fillRoundRect(0, 0, (int) (w * value), h, h, h);
            g2.dispose();
        }
    }
}
