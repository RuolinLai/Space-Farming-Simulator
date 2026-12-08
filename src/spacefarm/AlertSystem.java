package spacefarm;

import java.util.*;

public class AlertSystem {
    public enum AlertLevel { GREEN, YELLOW, RED }

    public record Alert(AlertLevel level, String code, String message) {}

    public static List<Alert> evaluate(SimulationEngine sim) {
        List<Alert> alerts = new ArrayList<>();

        // ── Life-critical (RED) ───────────────────────────────────────────
        if (sim.oxygen < 0.15)
            alerts.add(red("O2_CRITICAL", "O₂ CRITICAL " + Units.o2(sim.oxygen) + " — Make O₂ (electrolysis)"));
        if (sim.oxygen > 0.90)
            alerts.add(red("O2_HIGH", "O₂ EXCESS " + Units.o2(sim.oxygen) + " — Fire hazard, collect O₂ now"));
        if (sim.co2 > 0.75)
            alerts.add(red("CO2_TOXIC", "CO₂ TOXIC " + Units.co2(sim.co2) + " — Vent CO₂ / repair recycler"));
        if (sim.temperature > 30 || sim.temperature < 15)
            alerts.add(red("TEMP_EXTREME", "TEMPERATURE EXTREME — " + String.format("%.1f°C", sim.temperature)));
        if (sim.pumpFailed)
            alerts.add(red("PUMP_FAIL", "PUMP FAILURE — Roots cut off, repair pump"));
        if (sim.recyclerFailed)
            alerts.add(red("RECYCLER_FAIL", "AIR RECYCLER OFFLINE — CO₂ rising, cabin heating"));
        if (sim.lightFailed)
            alerts.add(red("LIGHT_FAIL", "LIGHT SYSTEM FAILED — Repair lights"));
        if (sim.batteryLevel < 0.05)
            alerts.add(red("BATTERY_DEAD", "POWER CRITICAL — Battery flat"));
        if (sim.radiationEvent)
            alerts.add(red("RADIATION", "SOLAR FLARE — Radiation shielding stressed"));
        if (sim.cropHealth < 0.10)
            alerts.add(red("CROP_DYING", "CROP FAILURE — Immediate intervention required"));

        // ── Degraded / Warning (YELLOW) ──────────────────────────────────
        if (sim.oxygen < 0.30 && sim.oxygen >= 0.15)
            alerts.add(yellow("O2_LOW", "O₂ low " + Units.o2(sim.oxygen) + " — consider electrolysis"));
        if (sim.oxygen > 0.85 && sim.oxygen <= 0.90)
            alerts.add(yellow("O2_HIGH_WARN", "O₂ high " + Units.o2(sim.oxygen) + " — collect O₂"));
        if (sim.oxygen < 0.30 && sim.oxygenReserve < 0.05)
            alerts.add(yellow("O2_TANK_EMPTY", "O₂ reserve tanks empty"));
        if (sim.co2 > 0.55 && sim.co2 <= 0.75)
            alerts.add(yellow("CO2_HIGH", "CO₂ elevated " + Units.co2(sim.co2)));
        if (sim.co2 < 0.06)
            alerts.add(yellow("CO2_LOW", "CO₂ depleted " + Units.co2(sim.co2) + " — plant growth stalling"));
        else if (sim.co2Availability() < 0.6)
            alerts.add(yellow("CO2_LIMITING", "CO₂ limiting growth " + Units.co2(sim.co2) + " — too many plants for the crew"));
        if (sim.water < 0.20)
            alerts.add(yellow("WATER_LOW", "Water low — " + Units.water(sim.water)));
        if (sim.nutrients < 0.20)
            alerts.add(yellow("NUTRIENTS_LOW", "Nutrient solution weak — " + Units.nutrients(sim.nutrients)));
        if (sim.pumpHealth < 0.30 && !sim.pumpFailed)
            alerts.add(yellow("PUMP_WORN", "Pump worn — " + Units.pct(sim.pumpHealth)));
        if (sim.lightSystemHealth < 0.30 && !sim.lightFailed)
            alerts.add(yellow("LIGHT_WORN", "Lights degraded — " + Units.pct(sim.lightSystemHealth)));
        if (sim.airRecyclerHealth < 0.30 && !sim.recyclerFailed)
            alerts.add(yellow("RECYCLER_WORN", "Recycler degraded — " + Units.pct(sim.airRecyclerHealth)));
        if (sim.batteryLevel < 0.25 && sim.batteryLevel >= 0.05)
            alerts.add(yellow("BATTERY_LOW", "Battery low — " + Units.battery(sim.batteryLevel)));
        if (sim.supplyDelayActive)
            alerts.add(yellow("SUPPLY_DELAY", "Earth comms delay — refills reduced"));
        if (sim.cropHealth < 0.40 && sim.cropHealth >= 0.10)
            alerts.add(yellow("CROP_STRESSED", "Crops under stress — health " + Units.pct(sim.cropHealth)));
        if (sim.temperature > 27 && sim.temperature <= 30)
            alerts.add(yellow("TEMP_HIGH", "Temperature elevated, check recycler — " + String.format("%.1f°C", sim.temperature)));

        // RED first, then YELLOW
        alerts.sort(Comparator.comparingInt(a -> a.level().ordinal() == 2 ? 0 : 1));

        if (alerts.isEmpty())
            alerts.add(new Alert(AlertLevel.GREEN, "ALL_OK", "All systems nominal — Life support stable"));

        return alerts;
    }

    public static AlertLevel overallLevel(List<Alert> alerts) {
        for (Alert a : alerts) if (a.level() == AlertLevel.RED)    return AlertLevel.RED;
        for (Alert a : alerts) if (a.level() == AlertLevel.YELLOW) return AlertLevel.YELLOW;
        return AlertLevel.GREEN;
    }

    private static Alert red(String code, String msg)    { return new Alert(AlertLevel.RED, code, msg); }
    private static Alert yellow(String code, String msg) { return new Alert(AlertLevel.YELLOW, code, msg); }
}
