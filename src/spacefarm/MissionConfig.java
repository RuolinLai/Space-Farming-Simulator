package spacefarm;

public class MissionConfig {
    // Crop selection
    public CropType cropType       = CropType.LETTUCE;
    public int      cropCount      = 20;          // number of plants
    public int yieldPerHarvest = 1;
    // Slider-driven parameters (0–100 scale)
    public int growthSpeed         = 50;   // affects how fast crops mature
    public int resourceEfficiency  = 50;   // reduces water/nutrient consumption
    public int automationLevel     = 50;   // how aggressively auto-refill triggers
    public int riskTolerance       = 50;   // low = safer thresholds, high = aggressive
    public int missionDays         = 20;   // planned mission length (simulated days)

    // Derived at mission start
    public double waterConsumptionRate() {
        return cropType.waterConsumption * cropCount * 0.05
               * (growthSpeed / 50.0)
               * (1.0 - (resourceEfficiency - 50) / 200.0);
    }

    public double nutrientConsumptionRate() {
        return cropType.nutrientConsumption * cropCount * 0.04
               * (growthSpeed / 50.0)
               * (1.0 - (resourceEfficiency - 50) / 200.0);
    }

    public double oxygenProductionRate() {
        return cropType.oxygenProduction * cropCount * 0.03
               * (growthSpeed / 50.0);
    }

    public double co2ConsumptionRate() {
        return cropType.co2Consumption * cropCount * 0.025
               * (growthSpeed / 50.0);
    }

    public double autoRefillThreshold() {
        // Higher risk tolerance → refill later (lower threshold)
        return 0.35 - (riskTolerance - 50) / 400.0;
    }

    /** Battery drain per tick during eclipse: more plants need more grow lights. */
    public double lightingPowerDraw() {
        return 0.0015 + 0.00004 * cropCount;
    }

    public double stressThreshold() {
        return 0.20 + (1.0 - cropType.stressResistance) * 0.15;
    }
}
