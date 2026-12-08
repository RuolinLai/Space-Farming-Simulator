package spacefarm;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Tests for the simulation rules. No external libraries: run with
 * run-tests.bat / run-tests.sh. Random events are switched off and the
 * random seed is fixed so every run behaves the same.
 */
public class SimulationEngineTest {

    private static final List<String> failures = new ArrayList<>();
    private static int passed = 0;

    public static void main(String[] args) {
        test("crew breathing lowers O2 when plants can't photosynthesise", SimulationEngineTest::crewConsumesOxygen);
        test("pump failure cuts off roots: growth stops, health falls",   SimulationEngineTest::pumpFailureStopsGrowth);
        test("recycler failure raises CO2 and temperature",               SimulationEngineTest::recyclerFailureRaisesCo2AndHeat);
        test("high CO2 stresses the crop",                                SimulationEngineTest::highCo2StressesCrop);
        test("collect oxygen fills tanks, vents the rest when full",      SimulationEngineTest::collectOxygenStoresAndVents);
        test("O2 tanks release automatically when cabin O2 is low",       SimulationEngineTest::tanksReleaseWhenLow);
        test("electrolysis turns water and power into O2",                SimulationEngineTest::electrolysisMakesOxygen);
        test("electrolysis refuses when battery is flat",                 SimulationEngineTest::electrolysisNeedsPower);
        test("no automation and no player: crop dies of thirst",          SimulationEngineTest::cropDiesWithoutWater);
        test("automation keeps water above its threshold",                SimulationEngineTest::automationHoldsWater);
        test("solar flare ends after 15 seconds",                         SimulationEngineTest::solarFlareEnds);
        test("comms delay reduces manual refills",                        SimulationEngineTest::supplyDelayReducesRefill);
        test("eclipse drains the battery, sunlight recharges it",         SimulationEngineTest::eclipseDrainsBattery);
        test("mission completes after the planned days",                  SimulationEngineTest::missionCompletes);
        test("simulation stops once the mission is over",                 SimulationEngineTest::stopsWhenOver);
        test("a well-run farm harvests and scores a good grade",          SimulationEngineTest::wellRunFarmScoresWell);
        test("unit conversions",                                          SimulationEngineTest::unitConversions);

        System.out.println();
        System.out.println(passed + " passed, " + failures.size() + " failed");
        failures.forEach(f -> System.out.println("  FAILED: " + f));
        System.exit(failures.isEmpty() ? 0 : 1);
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    static void crewConsumesOxygen() {
        SimulationEngine s = engine(config());
        s.failLight();
        double before = s.oxygen;
        run(s, 100);
        check(s.oxygen < before, "O2 should fall without photosynthesis: " + before + " -> " + s.oxygen);
    }

    static void pumpFailureStopsGrowth() {
        SimulationEngine s = engine(config());
        run(s, 50);
        s.failPump();
        run(s, 200);                       // let health settle
        double growth = s.cropGrowth;
        double water = s.water;
        run(s, 200);
        check(s.cropHealth < 0.3, "health should drop below 30%, was " + s.cropHealth);
        check(s.cropGrowth == growth, "growth should stop");
        check(Math.abs(s.water - water) < 1e-9, "no water should reach the roots");
    }

    static void recyclerFailureRaisesCo2AndHeat() {
        SimulationEngine ok = engine(config());
        SimulationEngine broken = engine(config());
        broken.failRecycler();
        run(ok, 1500);
        run(broken, 1500);
        check(broken.co2 > ok.co2 + 0.1, "CO2 should be clearly higher: " + broken.co2 + " vs " + ok.co2);
        check(broken.temperature > ok.temperature + 3, "cabin should be hotter: " + broken.temperature + " vs " + ok.temperature);
    }

    static void highCo2StressesCrop() {
        SimulationEngine s = engine(config());
        for (int i = 0; i < 300; i++) { s.co2 = 0.9; s.tick(); }
        check(s.cropHealth < 0.35, "health should fall toward 30%, was " + s.cropHealth);
    }

    static void collectOxygenStoresAndVents() {
        SimulationEngine s = engine(config());
        s.oxygen = 0.9;
        s.oxygenReserve = 0.0;
        s.collectOxygen();
        near(s.oxygen, 0.7, "cabin O2 after collecting");
        near(s.oxygenReserve, 0.2, "tank after collecting");

        s.oxygen = 0.9;
        s.oxygenReserve = 0.95;
        s.collectOxygen();
        near(s.oxygen, 0.7, "cabin O2 still drops when tanks are full (vented)");
        near(s.oxygenReserve, 1.0, "tank capped at full");
    }

    static void tanksReleaseWhenLow() {
        SimulationEngine s = engine(config());
        s.failLight();
        s.oxygen = 0.2;
        s.oxygenReserve = 0.5;
        run(s, 10);
        check(s.oxygenReserve < 0.5, "tanks should release O2");
        check(s.oxygen > 0.2, "cabin O2 should rise");
    }

    static void electrolysisMakesOxygen() {
        SimulationEngine s = engine(config());
        s.oxygen = 0.3; s.water = 0.8; s.batteryLevel = 0.8;
        s.makeOxygen();
        near(s.oxygen, 0.40, "O2 after electrolysis");
        near(s.water, 0.74, "water used");
        near(s.batteryLevel, 0.72, "battery used");
    }

    static void electrolysisNeedsPower() {
        SimulationEngine s = engine(config());
        s.oxygen = 0.3; s.batteryLevel = 0.05;
        s.makeOxygen();
        near(s.oxygen, 0.3, "O2 unchanged with flat battery");
    }

    static void cropDiesWithoutWater() {
        MissionConfig c = config();
        c.automationLevel = 0;
        SimulationEngine s = engine(c);
        run(s, 6000);
        check(!s.cropAlive, "crop should die; water=" + s.water + " health=" + s.cropHealth);
        check(s.isMissionOver(), "mission should be over");
    }

    static void automationHoldsWater() {
        MissionConfig c = config();
        c.automationLevel = 100;
        SimulationEngine s = engine(c);
        double minWater = 1;
        for (int i = 0; i < 3000; i++) {
            s.tick();
            if (s.co2 > 0.5) s.ventCO2();
            if (s.oxygen > 0.8) s.collectOxygen();
            minWater = Math.min(minWater, s.water);
        }
        check(minWater > c.stressThreshold(), "water should stay above stress threshold, min was " + minWater);
    }

    static void solarFlareEnds() {
        SimulationEngine s = engine(config());
        s.triggerSolarFlare();
        run(s, 149);
        check(s.radiationEvent, "flare should still be active after 14.9 s");
        run(s, 1);
        check(!s.radiationEvent, "flare should end after 15 s");
    }

    static void supplyDelayReducesRefill() {
        SimulationEngine s = engine(config());
        s.water = 0.5;
        s.triggerSupplyDelay();
        s.manualRefillWater();
        near(s.water, 0.58, "reduced refill during delay");
        run(s, 300);
        double w = s.water;
        s.manualRefillWater();
        near(s.water, Math.min(1.0, w + 0.2), "full refill after delay");
    }

    static void eclipseDrainsBattery() {
        SimulationEngine s = engine(config());
        s.batteryLevel = 0.5;
        run(s, 216);                       // whole sunlit part of the first orbit
        double afterSun = s.batteryLevel;
        check(afterSun > 0.5, "battery should charge in sunlight");
        run(s, 144);                       // eclipse
        check(s.batteryLevel < afterSun, "battery should drain in eclipse");
    }

    static void missionCompletes() {
        MissionConfig c = config();
        c.missionDays = 2;
        SimulationEngine s = engine(c);
        playWell(s, 2 * SimulationEngine.TICKS_PER_DAY);
        check(s.missionComplete, "mission should be complete");
        check(s.cropAlive, "crop should be alive");
    }

    static void stopsWhenOver() {
        MissionConfig c = config();
        c.missionDays = 1;
        SimulationEngine s = engine(c);
        playWell(s, SimulationEngine.TICKS_PER_DAY);
        long t = s.missionTick;
        run(s, 50);
        check(s.missionTick == t, "ticks should stop after the mission ends");
    }

    static void wellRunFarmScoresWell() {
        MissionConfig c = config();
        c.missionDays = 5;
        SimulationEngine s = engine(c);
        playWell(s, 5 * SimulationEngine.TICKS_PER_DAY);
        check(s.harvestCount >= 3, "should have harvested several times, got " + s.harvestCount);
        check("A".equals(s.grade()) || "B".equals(s.grade()),
              "grade should be A or B, got " + s.grade() + " (efficiency " + s.efficiency() + ")");
    }

    static void unitConversions() {
        near(Units.co2Ppm(0.4), 2000, "CO2 ppm");
        near(Units.o2Pct(0.5), 21.0, "O2 at 0.5 is Earth-normal 21%");
        near(Units.o2FromPct(21.0), 0.5, "O2 inverse");
        near(Units.waterL(0.25), 50, "water litres");
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private static MissionConfig config() {
        return new MissionConfig();                         // lettuce x20, defaults
    }

    private static SimulationEngine engine(MissionConfig c) {
        return new SimulationEngine(c, new Random(42), false);
    }

    private static void run(SimulationEngine s, int ticks) {
        for (int i = 0; i < ticks; i++) s.tick();
    }

    /** A sensible player: reacts to the obvious warnings. */
    private static void playWell(SimulationEngine s, int ticks) {
        for (int i = 0; i < ticks; i++) {
            if (i % 10 == 0) {
                if (s.oxygen > 0.8) s.collectOxygen();
                if (s.oxygen < 0.25) s.makeOxygen();
                if (s.co2 > 0.55) s.ventCO2();
                if (s.water < 0.3) s.manualRefillWater();
                if (s.nutrients < 0.3) s.manualRefillNutrients();
                if (s.pumpFailed || s.pumpHealth < 0.4) s.repairPump();
                if (s.recyclerFailed || s.airRecyclerHealth < 0.4) s.repairRecycler();
                if (s.lightFailed || s.lightSystemHealth < 0.4) s.repairLight();
            }
            s.tick();
        }
    }

    private static void test(String name, Runnable body) {
        try {
            body.run();
            passed++;
            System.out.println("  ok    " + name);
        } catch (AssertionError e) {
            failures.add(name + " — " + e.getMessage());
            System.out.println("  FAIL  " + name);
        }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void near(double actual, double expected, String what) {
        if (Math.abs(actual - expected) > 1e-6)
            throw new AssertionError(what + ": expected " + expected + " but was " + actual);
    }
}
