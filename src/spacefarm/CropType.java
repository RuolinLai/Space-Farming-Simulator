package spacefarm;

public enum CropType {
    LETTUCE  ("Lettuce",   "🥬", 0.6, 0.5, 1.4, 0.7, 0.85, "Fast growth, high O₂ output, low nutrients"),
    TOMATO   ("Tomato",    "🍅", 1.0, 1.2, 1.0, 1.0, 0.65, "Balanced crop, moderate resource use"),
    WHEAT    ("Wheat",     "🌾", 0.8, 0.7, 0.9, 0.8, 0.75, "Calorie-dense, good CO₂ absorption"),
    POTATO   ("Potato",    "🥔", 1.1, 1.4, 0.7, 1.1, 0.80, "High yield, heavy water consumer"),
    SOYBEAN  ("Soybean",   "🫘", 0.7, 0.9, 1.1, 0.9, 0.90, "Nitrogen-fixing, protein source"),
    SPINACH  ("Spinach",   "🍃", 0.5, 0.6, 1.3, 0.6, 0.95, "Very efficient, great for small modules");

    public final String displayName;
    public final String icon;
    public final double waterConsumption;   // per tick multiplier
    public final double nutrientConsumption;
    public final double oxygenProduction;   // O₂ produced per tick
    public final double co2Consumption;     // CO₂ consumed per tick
    public final double stressResistance;   // 0-1, higher = survives bad conditions longer
    public final String description;

    CropType(String name, String icon, double water, double nutrient,
             double o2prod, double co2cons, double stress, String desc) {
        this.displayName       = name;
        this.icon              = icon;
        this.waterConsumption  = water;
        this.nutrientConsumption = nutrient;
        this.oxygenProduction  = o2prod;
        this.co2Consumption    = co2cons;
        this.stressResistance  = stress;
        this.description       = desc;
    }
}
