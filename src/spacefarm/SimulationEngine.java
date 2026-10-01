package spacefarm;

import java.util.*;

/**
 * Closed-loop simulation engine. All values are 0.0–1.0 (fraction of max
 * capacity) except temperature (Celsius) and orbitAngle (degrees 0–360).
 */
public class SimulationEngine {

    // ── Environmental Variables ──────────────────────────────────────────────
    public double water = 0.85;
    public double nutrients = 0.80;
    public double oxygen = 0.75;
    public double co2 = 0.35;   // too low OR too high is bad
    public double temperature = 22.0;   // °C  (ideal 18-26)
    public double lightLevel = 0.80;   // 0-1
    public boolean cropAlive = true;

    // ── System Devices ───────────────────────────────────────────────────────
    public double pumpHealth = 1.0;  // hydroponics pump
    public double airRecyclerHealth = 1.0;
    public double lightSystemHealth = 1.0;
    public double batteryLevel = 0.90;

    // ── Crop State ───────────────────────────────────────────────────────────
    public double cropGrowth = 0.0;   // 0-1 → harvest at 1.0
    public double cropHealth = 1.0;
    public int harvestCount = 0;
    public double totalYield = 0.0;
    public double yield = 0;

    // ── Orbital / Time ───────────────────────────────────────────────────────
    public double orbitAngle = 0.0;   // degrees
    public long missionTick = 0;
    public double missionDays = 0;
    public boolean isInSunlight = true;

    // Orbital period: real ISS ~90min; we simulate ~60s = 1 orbit for playability
    private static final double ORBIT_SPEED_DEG_PER_TICK = 1.0; // 360 ticks/orbit at 100ms tick
    private static final double SUNLIT_FRACTION = 0.6; // 60% orbit in sun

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
        missionTick++;
        missionDays = missionTick / 240.0; // 240 ticks ≈ 1 simulated day

        if (cropAlive) {
            updateOrbit();
            updateDevices();
            updateResources();
            updateCrops();
            triggerRandomEvents();
            autoRefill();
            clampAll();
        }
    }

    // ── Orbital light cycle ──────────────────────────────────────────────────
    private void updateOrbit() {
        if (!cropAlive) {
            return;
        }
        orbitAngle = (orbitAngle + ORBIT_SPEED_DEG_PER_TICK) % 360.0;
        isInSunlight = orbitAngle < (SUNLIT_FRACTION * 360.0);

        if (isInSunlight && lightSystemHealth > 0.3) {
            // LED array + solar reflection → light stays bright
            double targetLight = lightSystemHealth * (pumpFailed ? 0.7 : 1.0);
            lightLevel = lerp(lightLevel, targetLight, 0.05);
            batteryLevel = Math.min(1.0, batteryLevel + 0.002 * lightSystemHealth);
        } else {
            // Eclipse: rely on battery-powered artificial lights
            double targetLight = batteryLevel > 0.2 ? lightSystemHealth * 0.75 : 0.1;
            lightLevel = lerp(lightLevel, targetLight, 0.05);
            batteryLevel = Math.max(0.0, batteryLevel - 0.003);
        }
    }

    // ── Device degradation ───────────────────────────────────────────────────
    private void updateDevices() {
        if (!cropAlive) {
            return;
        }
        if (!pumpFailed) {
            pumpHealth = Math.max(0, pumpHealth - 0.00005);
        }
        if (!recyclerFailed) {
            airRecyclerHealth = Math.max(0, airRecyclerHealth - 0.00004);
        }
        if (!lightFailed) {
            lightSystemHealth = Math.max(0, lightSystemHealth - 0.00003);
        }

        // Devices can malfunction at low health
        if (!pumpFailed && pumpHealth < 0.1 && rng.nextDouble() < 0.002) {
            failPump();
        }
        if (!recyclerFailed && airRecyclerHealth < 0.1 && rng.nextDouble() < 0.002) {
            failRecycler();
        }
        if (!lightFailed && lightSystemHealth < 0.1 && rng.nextDouble() < 0.002) {
            failLight();
        }
    }

    // ── Resource dynamics (the coupled system) ───────────────────────────────
    private void updateResources() {
        if (!cropAlive) {
            return;
        }
        double waterRate = cfg.waterConsumptionRate() / 1000.0;
        double nutrientRate = cfg.nutrientConsumptionRate() / 1000.0;
        double o2Rate = cfg.oxygenProductionRate() / 1000.0;
        double co2Rate = cfg.co2ConsumptionRate() / 1000.0;

        // Pump failure → water/nutrient delivery stops
        double pumpFactor = pumpFailed ? 0.0 : Math.sqrt(pumpHealth);
        // Recycler failure → O₂ no longer recycled, CO₂ accumulates
        double recyclerFactor = recyclerFailed ? 0.0 : Math.sqrt(airRecyclerHealth);
        // Light affects photosynthesis
        double photoFactor = lightLevel * (isInSunlight ? 1.0 : 0.7);

        // Water & nutrients consumed by crops (scaled by light/health)
        water -= waterRate * photoFactor * pumpFactor;
        nutrients -= nutrientRate * photoFactor * pumpFactor;

        // O₂ / CO₂ exchange (closed loop!)
        //   Plants: consume CO₂, produce O₂ during photosynthesis
        //   Crew/systems: consume O₂, produce CO₂ (constant background)
        double plantO2prod = o2Rate * photoFactor * cropHealth;
        double plantCO2cons = co2Rate * photoFactor * cropHealth;

        oxygen += plantO2prod * recyclerFactor;
        oxygen += 0.00001; //
        if (oxygen >= 1.0) {
            handleDeath();
            return;
        }

        co2 -= plantCO2cons * photoFactor;
        co2 += 0.0006; // crew + systems background production

        // Temperature: rises in sunlight, drops in eclipse; recycler helps regulate
        double targetTemp = isInSunlight ? 24.0 : 19.0;
        if (recyclerFailed) {
            targetTemp += 3.0;
        }
        if (radiationEvent) {
            targetTemp += 2.0;
        }
        temperature = lerp(temperature, targetTemp, 0.002);

        // High O₂ = fire risk (log warning); handled by AlertSystem
        // Low CO₂ = plant starvation (crop health drops below)
    }

    // ── Crop growth logic ────────────────────────────────────────────────────
    private void updateCrops() {
        if (!cropAlive) {
            return;
        }
        // Stress factors
        double waterStress = water < cfg.stressThreshold() ? water / cfg.stressThreshold() : 1.0;
        double nutrientStress = nutrients < cfg.stressThreshold() ? nutrients / cfg.stressThreshold() : 1.0;
        double tempStress = (temperature < 15 || temperature > 32) ? 0.4 : 1.0;
        double co2Stress = (co2 < 0.1 || co2 > 0.8) ? 0.3 : 1.0;
        double lightStress = lightLevel < 0.2 ? lightLevel / 0.2 : 1.0;
        double radStress = radiationEvent ? 0.5 : 1.0;

        double overallStress = waterStress * nutrientStress * tempStress
                * co2Stress * lightStress * radStress;

        // Health drifts toward stress level
        cropHealth = lerp(cropHealth, overallStress, 0.003);

        // Growth requires health > 30%, light, CO₂, water
        // Growth requires health > 30%, light, CO₂, water
        if (cropHealth > 0.30 && water > 0.05 && co2 > 0.05) {
            // double growthRate = 0.00008 * (cfg.growthSpeed / 50.0) * cropHealth
            //                   * lightLevel * Math.min(1.0, co2 / 0.3);
            double baseGrowthPerTick = 0.009;
            double growthRate = baseGrowthPerTick * (cfg.growthSpeed / 100.0)
                    * cropHealth * lightLevel * Math.min(1.0, co2 / 0.3);
            cropGrowth = Math.min(1.0, cropGrowth + growthRate);
        }
        // Harvest cycle
        if (cropGrowth >= 1.0) {

            harvestCount++;

            yield = cropHealth * cfg.cropCount * cfg.yieldPerHarvest;

            totalYield += yield;

            cropGrowth = 0.0;

            cropHealth = Math.min(1.0, cropHealth + 0.1);

            log("🌾 Harvest #" + harvestCount
                    + " complete — yield: "
                    + String.format("%.1f", yield) + " kg");
        }
        cropHealth = lerp(cropHealth, overallStress, 0.05);

        // 3. 【新增】死亡判定：如果健康值跌破临界点
        if (cropHealth < 0.05) {
            handleDeath();
            return; // 植物死了，本轮就不再计算生长了
        }
    }

    private void handleDeath() {
        cropAlive = false;
        if (cropGrowth > 0 || cropHealth > 0) { // 确保只记录一次日志
            cropGrowth = 0.0;
            cropHealth = 0.0;
            log("💀 CRITICAL: The crops have withered and died!");
        }
    }

    // ── Random space events ──────────────────────────────────────────────────
    private void triggerRandomEvents() {
        if (!cropAlive) {
            return;
        }
        if (eventCooldown > 0) {
            eventCooldown--;
            return;
        }
        nextEventIn--;
        if (nextEventIn > 0) {
            return;
        }

        nextEventIn = 250 + rng.nextInt(500);
        eventCooldown = 100;

        int roll = rng.nextInt(10);
        if (roll == 0) {
            // Solar flare / radiation burst
            radiationEvent = true;
            eventCooldown = 150;
            log("☢️ SOLAR FLARE detected — radiation elevated for 15s");
            // schedule clearance
            new javax.swing.Timer(15000, e -> {
                radiationEvent = false;
                ((javax.swing.Timer) e.getSource()).stop();
            }).start();
        } else if (roll == 1) {
            // Micrometeorite impact → device damage
            double target = rng.nextDouble();
            if (target < 0.33) {
                pumpHealth = Math.max(0.05, pumpHealth - 0.3);
                log("💥 Micrometeorite hit! Pump damaged.");
            } else if (target < 0.66) {
                airRecyclerHealth = Math.max(0.05, airRecyclerHealth - 0.3);
                log("💥 Micrometeorite hit! Air recycler damaged.");
            } else {
                lightSystemHealth = Math.max(0.05, lightSystemHealth - 0.3);
                log("💥 Micrometeorite hit! Light system damaged.");
            }
        } else if (roll == 2) {
            // Supply delay — nutrients drop faster for a while
            supplyDelayActive = true;
            log("📡 Earth comms delay — resupply request pending (+8 min lag)");
            new javax.swing.Timer(30000, e -> {
                supplyDelayActive = false;
                ((javax.swing.Timer) e.getSource()).stop();
            }).start();
        } else if (roll == 3) {
            // CO₂ scrubber partial failure
            co2 = Math.min(1.0, co2 + 0.15);
            log("🫁 CO₂ spike — scrubber partially offline");
        }
    }

    // ── Auto-refill (based on automation level) ──────────────────────────────
    private void autoRefill() {
        if (!cropAlive) {
            return;
        }
        if (cfg.automationLevel < 10) {
            return;
        }
        double threshold = cfg.autoRefillThreshold();

        // 只有当资源真的很低（比如低于阈值的一半）才补给，或者减小补给量
        if (water < threshold && !pumpFailed && rng.nextDouble() < 0.3) { // 增加随机性
            water = Math.min(1.0, water + 0.001);
        }
    }

    // ── Manual controls ──────────────────────────────────────────────────────
    public void manualRefillWater() {
        if (!cropAlive) {
            return;
        }
        water = Math.min(1.0, water + 0.20);
        log("💧 Manual water top-up");

    }

    public void manualRefillNutrients() {
        if (!cropAlive) {
            return;
        }
        nutrients = Math.min(1.0, nutrients + 0.20);
        log("🧪 Manual nutrient dosing");
    }

    public void ventCO2() {
        if (!cropAlive) {
            return;
        }
        co2 = Math.max(0.0, co2 - 0.15);
        log("🌬️ CO₂ vented");
    }

    public void repairPump() {
        if (!cropAlive) {
            return;
        }
        if (pumpFailed) {
            pumpFailed = false;
            pumpHealth = 0.70;
            log("🔧 Pump repaired (70%)");
        } else {
            pumpHealth = Math.min(1.0, pumpHealth + 0.30);
            log("🔧 Pump serviced");
        }
    }

    public void repairRecycler() {
        if (!cropAlive){
            return;
        }
        if (recyclerFailed) {
            recyclerFailed = false;
            airRecyclerHealth = 0.70;
            log("🔧 Air recycler repaired");
        } else {
            airRecyclerHealth = Math.min(1.0, airRecyclerHealth + 0.30);
            log("🔧 Recycler serviced");
        }
    }

    public void repairLight() {
        if (!cropAlive){
            return;
        }
        if (lightFailed) {
            lightFailed = false;
            lightSystemHealth = 0.70;
            log("🔧 Light system repaired");
        } else {
            lightSystemHealth = Math.min(1.0, lightSystemHealth + 0.30);
            log("🔧 Light serviced");
        }
    }

    // ── Device failure methods ───────────────────────────────────────────────
    public void failPump() {
        pumpFailed = true;
        pumpHealth = 0;
        log("🚨 PUMP FAILURE — water distribution stopped!");
    }

    public void failRecycler() {
        recyclerFailed = true;
        airRecyclerHealth = 0;
        log("🚨 AIR RECYCLER FAILURE — O₂ recycling offline!");
    }

    public void failLight() {
        lightFailed = true;
        lightSystemHealth = 0;
        lightLevel = 0.05;
        log("🚨 LIGHT SYSTEM FAILURE — photosynthesis at risk!");
    }

    // ── Accessors ────────────────────────────────────────────────────────────
    public List<String> getEventLog() {
        return eventLog;
    }

    public void clearOldLogs() {
        if (eventLog.size() > 40) {
            eventLog.subList(0, 10).clear();
    
        }}

    private void log(String msg) {
        eventLog.add(String.format("[Day %.1f] %s", missionDays, msg));
        System.out.println(msg);
    }

    private void clampAll() {
        water = clamp(water, 0, 1);
        nutrients = clamp(nutrients, 0, 1);
        oxygen = clamp(oxygen, 0, 1);
        co2 = clamp(co2, 0, 1);
        temperature = clamp(temperature, 0, 50);
        lightLevel = clamp(lightLevel, 0, 1);
        batteryLevel = clamp(batteryLevel, 0, 1);
        cropHealth = clamp(cropHealth, 0, 1);
        cropGrowth = clamp(cropGrowth, 0, 1);
    }

    public void collectOxygen() {
        if (!cropAlive){
            return;
        }
        oxygen -= 0.2;
        clampAll();
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
