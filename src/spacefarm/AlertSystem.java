package spacefarm;

import java.util.*;

public class AlertSystem {
    public enum AlertLevel { GREEN, YELLOW, RED }

    public record Alert(AlertLevel level, String code, String message) {}

    public static List<Alert> evaluate(SimulationEngine sim) {
        List<Alert> alerts = new ArrayList<>();

        // ── Life-critical (RED) ───────────────────────────────────────────
        if (sim.oxygen < 0.15)
            alerts.add(new Alert(AlertLevel.RED, "O2_CRITICAL", "O₂ CRITICAL — Hypoxia risk imminent"));
        if (sim.oxygen > 0.90)
            alerts.add(new Alert(AlertLevel.RED, "O2_HIGH", "O₂ EXCESS — Fire hazard in module"));
        if (sim.co2 > 0.75)
            alerts.add(new Alert(AlertLevel.RED, "CO2_TOXIC", "CO₂ TOXIC — Hypercapnia risk"));
        if (sim.temperature > 34 || sim.temperature < 10)
            alerts.add(new Alert(AlertLevel.RED, "TEMP_EXTREME", "TEMPERATURE EXTREME — " + String.format("%.1f°C", sim.temperature)));
        if (sim.pumpFailed)
            alerts.add(new Alert(AlertLevel.RED, "PUMP_FAIL", "PUMP FAILURE — Water distribution offline"));
        if (sim.recyclerFailed)
            alerts.add(new Alert(AlertLevel.RED, "RECYCLER_FAIL", "AIR RECYCLER OFFLINE — O₂ not recycling"));
        if (sim.lightFailed)
            alerts.add(new Alert(AlertLevel.RED, "LIGHT_FAIL", "LIGHT SYSTEM FAILED — Photosynthesis halted"));
        if (sim.batteryLevel < 0.05)
            alerts.add(new Alert(AlertLevel.RED, "BATTERY_DEAD", "POWER CRITICAL — Emergency reserve only"));
        if (sim.radiationEvent)
            alerts.add(new Alert(AlertLevel.RED, "RADIATION", "SOLAR FLARE — Radiation shielding stressed"));
        if (sim.cropHealth < 0.10)
            alerts.add(new Alert(AlertLevel.RED, "CROP_DYING", "CROP FAILURE — Immediate intervention required"));

        // ── Degraded / Warning (YELLOW) ──────────────────────────────────
        if (sim.oxygen < 0.30 && sim.oxygen >= 0.15)
            alerts.add(new Alert(AlertLevel.YELLOW, "O2_LOW", "O₂ LOW — " + pct(sim.oxygen)));
        if (sim.co2 > 0.55 && sim.co2 <= 0.75)
            alerts.add(new Alert(AlertLevel.YELLOW, "CO2_HIGH", "CO₂ ELEVATED — " + pct(sim.co2)));
        if (sim.co2 < 0.08)
            alerts.add(new Alert(AlertLevel.YELLOW, "CO2_LOW", "CO₂ DEPLETED — Plant growth stalling"));
        if (sim.water < 0.20)
            alerts.add(new Alert(AlertLevel.YELLOW, "WATER_LOW", "Water reserves low — " + pct(sim.water)));
        if (sim.nutrients < 0.20)
            alerts.add(new Alert(AlertLevel.YELLOW, "NUTRIENTS_LOW", "Nutrient solution low — " + pct(sim.nutrients)));
        if (sim.pumpHealth < 0.30 && !sim.pumpFailed)
            alerts.add(new Alert(AlertLevel.YELLOW, "PUMP_WORN", "Pump health critical — " + pct(sim.pumpHealth)));
        if (sim.airRecyclerHealth < 0.30 && !sim.recyclerFailed)
            alerts.add(new Alert(AlertLevel.YELLOW, "RECYCLER_WORN", "Recycler degraded — " + pct(sim.airRecyclerHealth)));
        if (sim.batteryLevel < 0.25)
            alerts.add(new Alert(AlertLevel.YELLOW, "BATTERY_LOW", "Battery depleting — " + pct(sim.batteryLevel)));
        if (sim.supplyDelayActive)
            alerts.add(new Alert(AlertLevel.YELLOW, "SUPPLY_DELAY", "Earth comms delay — resupply pending"));
        if (sim.cropHealth < 0.40 && sim.cropHealth >= 0.10)
            alerts.add(new Alert(AlertLevel.YELLOW, "CROP_STRESSED", "Crops under stress — health " + pct(sim.cropHealth)));
        if (sim.temperature > 28 && sim.temperature <= 34)
            alerts.add(new Alert(AlertLevel.YELLOW, "TEMP_HIGH", "Module temperature elevated — " + String.format("%.1f°C", sim.temperature)));

        // Sort: RED first, then YELLOW, then GREEN
        alerts.sort(Comparator.comparingInt(a -> a.level() == AlertLevel.RED ? 0 : a.level() == AlertLevel.YELLOW ? 1 : 2));

        // If nothing bad → all green
        if (alerts.isEmpty())
            alerts.add(new Alert(AlertLevel.GREEN, "ALL_OK", "All systems nominal — Life support stable"));

        return alerts;
    }

    public static AlertLevel overallLevel(List<Alert> alerts) {
        for (Alert a : alerts) if (a.level() == AlertLevel.RED)    return AlertLevel.RED;
        for (Alert a : alerts) if (a.level() == AlertLevel.YELLOW) return AlertLevel.YELLOW;
        return AlertLevel.GREEN;
    }

    private static String pct(double v) { return String.format("%.0f%%", v * 100); }
}
