package spacefarm;

import java.util.*;

/**
 * Closed-loop simulation engine. All values are 0.0–1.0 (fraction of max
 * capacity) except temperature (Celsius) and orbitAngle (degrees 0–360).
 *
 * The loop being modelled:
 *   crew      : O₂  →  CO₂            (breathing, never stops)
 *   plants    : CO₂ + water + nutrients + light  →  O₂ + biomass
 *   recycler  : scrubs CO₂, recovers some O₂, regulates cabin temperature
 *   pump      : moves water/nutrient solution from the reservoir to the roots
 *   lights    : powered by solar panels in sunlight, by the battery in eclipse
 */
public class SimulationEngine {

    // ── Environmental Variables ──────────────────────────────────────────────
    public double water = 0.85;
    public double nutrients = 0.80;
    public double oxygen = 0.60;
    public double oxygenReserve = 0.30;   // pressurised O₂ tanks
    public double co2 = 0.35;             // too low OR too high is bad
    public double temperature = 22.0;     // °C  (ideal 18-27)
    public double lightLevel = 0.80;      // 0-1
    public boolean cropAlive = true;

    // ── System Devices ───────────────────────────────────────────────────────
    public double pumpHealth = 1.0;       // hydroponics pump
    public double airRecyclerHealth = 1.0;
    public double lightSystemHealth = 1.0;
    public double batteryLevel = 0.90;

    // ── Crop State ───────────────────────────────────────────────────────────
    public double cropGrowth = 0.0;       // 0-1 → harvest at 1.0
    public double cropHealth = 1.0;
    public int harvestCount = 0;
    public double totalYield = 0.0;
    public double yield = 0;

    // ── Orbital / Time ───────────────────────────────────────────────────────
    public double orbitAngle = 0.0;       // degrees
    public long missionTick = 0;
    public double missionDays = 0;
    public boolean isInSunlight = true;

    // Real ISS orbit ≈ 90 min; we compress one orbit into 36 s for playability
    private static final double ORBIT_SPEED_DEG_PER_TICK = 1.0;
    private static final double SUNLIT_FRACTION = 0.6;      // 60% of the orbit in sunlight

    // ── Tunable rates (per 100 ms tick) ──────────────────────────────────────
    private static final double SOLAR_CHARGE      = 0.0022;  // battery gain in sunlight
    private static final double ECLIPSE_DIMMING   = 0.75;    // lights dimmed on battery power
    private static final double CREW_O2_USE       = 0.0006;  // crew breathing
    private static final double CREW_CO2_OUTPUT   = 0.0006;
    private static final double RECYCLER_CO2_SCRUB  = 0.00025;
    private static final double RECYCLER_O2_RECOVER = 0.00012;
    private static final double O2_EMERGENCY_LEVEL  = 0.25;  // tanks open below this
    private static final double O2_TANK_FLOW        = 0.002;
    private static final double AUTO_REFILL_MAX     = 0.0015; // at 100% automation
    private static final double MANUAL_REFILL       = 0.20;
    private static final double DELAYED_REFILL      = 0.08;  // during Earth comms delay

    // ── Flags ────────────────────────────────────────────────────────────────
    public boolean pumpFailed = false;
    public boolean recyclerFailed = false;
    public boolean lightFailed = false;
    public boolean radiationEvent = false;
    public boolean supplyDelayActive = false;

    // ── Random Events ────────────────────────────────────────────────────────
    private final Random rng = new Random();
    private int nextEventIn = 300 + rng.nextInt(400);
    private int eventCooldown = 0;

    private final MissionConfig cfg;
    private final List<String> eventLog = new ArrayList<>();

    public SimulationEngine(MissionConfig cfg) {
        this.cfg = cfg;
    }

    // ── Main tick (called every 100ms) ───────────────────────────────────────
    public void tick() {
        if (!cropAlive) return;
        missionTick++;
        missionDays = missionTick / 240.0; // 240 ticks ≈ 1 simulated day

        updateOrbit();
        updateDevices();
        updateResources();
        updateCrops();
        triggerRandomEvents();
        autoRefill();
        clampAll();
    }

    // ── Orbital light cycle ──────────────────────────────────────────────────
    private void updateOrbit() {
        orbitAngle = (orbitAngle + ORBIT_SPEED_DEG_PER_TICK) % 360.0;
        isInSunlight = orbitAngle < (SUNLIT_FRACTION * 360.0);

        // How bright the grow lights can be, given their condition
        double lightCapacity = lightFailed ? 0.0 : lightSystemHealth;
        double targetLight;

        if (isInSunlight) {
            // Solar panels power the grow lights and charge the battery
            targetLight = lightCapacity;
            batteryLevel += SOLAR_CHARGE;
        } else if (batteryLevel > 0.05) {
            // Eclipse: lights run on the battery, dimmed to save power.
            // More plants = more grow lights = faster drain.
            targetLight = lightCapacity * ECLIPSE_DIMMING;
            if (lightCapacity > 0) batteryLevel -= cfg.lightingPowerDraw();
        } else {
            // Battery flat: module goes dark until the sun comes back
            targetLight = 0.05;
        }
        lightLevel = lerp(lightLevel, targetLight, 0.05);
    }

    // ── Device degradation ───────────────────────────────────────────────────
    private void updateDevices() {
        double wear = radiationEvent ? 3.0 : 1.0;   // solar flares age electronics faster
        if (!pumpFailed)     pumpHealth        = Math.max(0, pumpHealth        - 0.00005 * wear);
        if (!recyclerFailed) airRecyclerHealth = Math.max(0, airRecyclerHealth - 0.00004 * wear);
        if (!lightFailed)    lightSystemHealth = Math.max(0, lightSystemHealth - 0.00003 * wear);

        // Worn-out devices can break down
        if (!pumpFailed     && pumpHealth        < 0.1 && rng.nextDouble() < 0.002) failPump();
        if (!recyclerFailed && airRecyclerHealth < 0.1 && rng.nextDouble() < 0.002) failRecycler();
        if (!lightFailed    && lightSystemHealth < 0.1 && rng.nextDouble() < 0.002) failLight();
    }

    /** How much of the nutrient solution the pump actually delivers to the roots (0–1). */
    public double pumpDelivery() {
        return pumpFailed ? 0.0 : Math.sqrt(pumpHealth);
    }

    /** How effectively the air recycler is working (0–1). */
    public double recyclerEfficiency() {
        return recyclerFailed ? 0.0 : Math.sqrt(airRecyclerHealth);
    }

    /** Photosynthesis slows down when there is little CO₂ to fix. */
    private double co2Availability() {
        return Math.min(1.0, co2 / 0.3);
    }

    // ── Resource dynamics (the coupled system) ───────────────────────────────
    private void updateResources() {
        double waterRate    = cfg.waterConsumptionRate()   / 1000.0;
        double nutrientRate = cfg.nutrientConsumptionRate() / 1000.0;
        double o2Rate       = cfg.oxygenProductionRate()   / 1000.0;
        double co2Rate      = cfg.co2ConsumptionRate()     / 1000.0;

        // Roots can only take up what the pump delivers; bright light = faster transpiration
        double uptake = lightLevel * pumpDelivery() * cropHealth;
        water     -= waterRate    * uptake;
        nutrients -= nutrientRate * uptake;

        // Photosynthesis: CO₂ in, O₂ out — needs light, healthy plants and CO₂
        double photosynthesis = lightLevel * cropHealth * co2Availability();
        oxygen += o2Rate  * photosynthesis;
        co2    -= co2Rate * photosynthesis;

        // Crew breathing never stops
        oxygen -= CREW_O2_USE;
        co2    += CREW_CO2_OUTPUT;

        // Air recycler scrubs CO₂ and recovers part of its oxygen
        double rec = recyclerEfficiency();
        co2    -= RECYCLER_CO2_SCRUB * rec * Math.min(1.0, co2 / 0.2);
        oxygen += RECYCLER_O2_RECOVER * rec;

        // Emergency: O₂ tanks open automatically when cabin O₂ gets low
        if (oxygen < O2_EMERGENCY_LEVEL && oxygenReserve > 0) {
            double flow = Math.min(O2_TANK_FLOW, oxygenReserve);
            oxygen += flow;
            oxygenReserve -= flow;
        }

        // Temperature: sun heats the module, eclipse cools it.
        // The recycler also runs the cooling loop, so if it fails the cabin overheats.
        double targetTemp = isInSunlight ? 24.0 : 19.0;
        if (recyclerFailed) targetTemp += 6.0;
        if (radiationEvent) targetTemp += 4.0;
        temperature = lerp(temperature, targetTemp, 0.002);
    }

    // ── Crop growth logic ────────────────────────────────────────────────────
    private void updateCrops() {
        double st = cfg.stressThreshold();

        // Each factor is 1.0 when fine and drops toward 0 when it hurts the plants
        double waterStress    = water     < st ? water     / st : 1.0;
        double nutrientStress = nutrients < st ? nutrients / st : 1.0;
        double supplyStress   = pumpFailed ? 0.2 : 0.6 + 0.4 * pumpDelivery(); // roots dry out without the pump
        double tempStress     = (temperature < 15 || temperature > 30) ? 0.4
                              : (temperature < 18 || temperature > 27) ? 0.75 : 1.0;
        double co2Stress      = (co2 < 0.1 || co2 > 0.8) ? 0.3 : 1.0;
        double o2Stress       = oxygen > 0.85 ? 0.7     // photorespiration: high O₂ inhibits photosynthesis
                              : oxygen < 0.10 ? 0.5 : 1.0;
        double lightStress    = lightLevel < 0.2 ? lightLevel / 0.2 : 1.0;
        double radStress      = radiationEvent ? 0.5 + 0.3 * cfg.cropType.stressResistance : 1.0;

        double overallStress = waterStress * nutrientStress * supplyStress * tempStress
                             * co2Stress * o2Stress * lightStress * radStress;

        // Health drifts toward what the environment allows (~5 s time constant)
        cropHealth = lerp(cropHealth, overallStress, 0.02);

        // Growth requires health > 30%, light, CO₂ and water
        if (cropHealth > 0.30 && water > 0.05) {
            double growthRate = 0.009 * (cfg.growthSpeed / 100.0)
                              * cropHealth * lightLevel * co2Availability();
            cropGrowth = Math.min(1.0, cropGrowth + growthRate);
        }

        // Harvest cycle
        if (cropGrowth >= 1.0) {
            harvestCount++;
            yield = cropHealth * cfg.cropCount * cfg.yieldPerHarvest;
            totalYield += yield;
            cropGrowth = 0.0;
            log("Harvest #" + harvestCount + " complete — yield: "
                    + String.format("%.1f", yield) + " kg");
        }

        // Death: plants cannot recover once health collapses
        if (cropHealth < 0.05) handleDeath();
    }

    private void handleDeath() {
        if (!cropAlive) return;
        cropAlive = false;
        cropGrowth = 0.0;
        cropHealth = 0.0;
        log("CRITICAL: The crops have withered and died!");
    }

    // ── Random space events ──────────────────────────────────────────────────
    private void triggerRandomEvents() {
        if (eventCooldown > 0) {
            eventCooldown--;
            return;
        }
        if (--nextEventIn > 0) return;

        nextEventIn = 250 + rng.nextInt(500);
        eventCooldown = 100;

        int roll = rng.nextInt(10);
        if (roll == 0) {
            radiationEvent = true;
            eventCooldown = 150;
            log("SOLAR FLARE detected — radiation elevated for 15s");
            javax.swing.Timer t = new javax.swing.Timer(15000, e -> radiationEvent = false);
            t.setRepeats(false);
            t.start();
        } else if (roll == 1) {
            double target = rng.nextDouble();
            if (target < 0.33) {
                pumpHealth = Math.max(0.05, pumpHealth - 0.3);
                log("Micrometeorite hit! Pump damaged.");
            } else if (target < 0.66) {
                airRecyclerHealth = Math.max(0.05, airRecyclerHealth - 0.3);
                log("Micrometeorite hit! Air recycler damaged.");
            } else {
                lightSystemHealth = Math.max(0.05, lightSystemHealth - 0.3);
                log("Micrometeorite hit! Light system damaged.");
            }
        } else if (roll == 2) {
            supplyDelayActive = true;
            log("Earth comms delay — manual refills reduced for 30s");
            javax.swing.Timer t = new javax.swing.Timer(30000, e -> supplyDelayActive = false);
            t.setRepeats(false);
            t.start();
        } else if (roll == 3) {
            co2 = Math.min(1.0, co2 + 0.15);
            log("CO₂ spike — scrubber partially offline");
        }
    }

    // ── Auto-refill (based on automation level) ──────────────────────────────
    private void autoRefill() {
        if (cfg.automationLevel < 10 || pumpFailed) return;   // the pump does the dosing
        double threshold = cfg.autoRefillThreshold();
        double amount = AUTO_REFILL_MAX * cfg.automationLevel / 100.0;
        if (water < threshold)     water     += amount;
        if (nutrients < threshold) nutrients += amount;
    }

    // ── Manual controls ──────────────────────────────────────────────────────
    private double refillAmount() {
        return supplyDelayActive ? DELAYED_REFILL : MANUAL_REFILL;
    }

    public void manualRefillWater() {
        if (!cropAlive) return;
        water = Math.min(1.0, water + refillAmount());
        log(supplyDelayActive ? "Water top-up (reduced — resupply delayed)" : "Manual water top-up");
    }

    public void manualRefillNutrients() {
        if (!cropAlive) return;
        nutrients = Math.min(1.0, nutrients + refillAmount());
        log(supplyDelayActive ? "Nutrient dosing (reduced — resupply delayed)" : "Manual nutrient dosing");
    }

    public void ventCO2() {
        if (!cropAlive) return;
        co2 = Math.max(0.0, co2 - 0.15);
        log("CO₂ vented");
    }

    /**
     * Remove excess cabin O₂ (never below 30%): compress it into the reserve
     * tanks, and vent whatever doesn't fit overboard.
     */
    public void collectOxygen() {
        if (!cropAlive) return;
        double amount = Math.min(0.20, Math.max(0, oxygen - 0.30));
        if (amount <= 0.001) {
            log("Cabin O₂ too low to collect");
            return;
        }
        double stored = Math.min(amount, 1.0 - oxygenReserve);
        oxygen -= amount;
        oxygenReserve += stored;
        if (stored >= amount - 0.001) {
            log(String.format("Stored %.0f%% O₂ in reserve tanks", amount * 100));
        } else {
            log(String.format("O₂ tanks full — stored %.0f%%, vented %.0f%% overboard",
                    stored * 100, (amount - stored) * 100));
        }
    }

    public void repairPump() {
        if (!cropAlive) return;
        if (pumpFailed) {
            pumpFailed = false;
            pumpHealth = 0.70;
            log("Pump repaired (70%)");
        } else {
            pumpHealth = Math.min(1.0, pumpHealth + 0.30);
            log("Pump serviced");
        }
    }

    public void repairRecycler() {
        if (!cropAlive) return;
        if (recyclerFailed) {
            recyclerFailed = false;
            airRecyclerHealth = 0.70;
            log("Air recycler repaired (70%)");
        } else {
            airRecyclerHealth = Math.min(1.0, airRecyclerHealth + 0.30);
            log("Recycler serviced");
        }
    }

    public void repairLight() {
        if (!cropAlive) return;
        if (lightFailed) {
            lightFailed = false;
            lightSystemHealth = 0.70;
            log("Light system repaired (70%)");
        } else {
            lightSystemHealth = Math.min(1.0, lightSystemHealth + 0.30);
            log("Light serviced");
        }
    }

    // ── Device failure methods ───────────────────────────────────────────────
    public void failPump() {
        pumpFailed = true;
        pumpHealth = 0;
        log("PUMP FAILURE — roots no longer receiving water/nutrients!");
    }

    public void failRecycler() {
        recyclerFailed = true;
        airRecyclerHealth = 0;
        log("AIR RECYCLER FAILURE — CO₂ building up, cooling offline!");
    }

    public void failLight() {
        lightFailed = true;
        lightSystemHealth = 0;
        lightLevel = 0.05;
        log("LIGHT SYSTEM FAILURE — photosynthesis at risk!");
    }

    // ── Accessors ────────────────────────────────────────────────────────────
    public List<String> getEventLog() {
        return eventLog;
    }

    public void clearOldLogs() {
        if (eventLog.size() > 40) eventLog.subList(0, 10).clear();
    }

    private void log(String msg) {
        eventLog.add(String.format("[Day %.1f] %s", missionDays, msg));
    }

    private void clampAll() {
        water         = clamp(water, 0, 1);
        nutrients     = clamp(nutrients, 0, 1);
        oxygen        = clamp(oxygen, 0, 1);
        oxygenReserve = clamp(oxygenReserve, 0, 1);
        co2           = clamp(co2, 0, 1);
        temperature   = clamp(temperature, 0, 50);
        lightLevel    = clamp(lightLevel, 0, 1);
        batteryLevel  = clamp(batteryLevel, 0, 1);
        cropHealth    = clamp(cropHealth, 0, 1);
        cropGrowth    = clamp(cropGrowth, 0, 1);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
