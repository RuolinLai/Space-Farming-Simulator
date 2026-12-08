package spacefarm;

/**
 * Converts the engine's normalised 0–1 values into real physical units for display.
 * The simulation itself works in fractions so the maths stays simple; everything
 * the player reads goes through here.
 */
public final class Units {
    private Units() {}

    // ── Scales ───────────────────────────────────────────────────────────────
    public static final double WATER_TANK_L      = 200.0;  // hydroponic reservoir
    public static final double EC_MAX_MS_CM      = 2.5;    // nutrient strength (electrical conductivity)
    public static final double O2_MIN_PCT        = 15.0;   // cabin O₂ at 0.0
    public static final double O2_RANGE_PCT      = 12.0;   // cabin O₂ at 1.0 = 27%
    public static final double CO2_MAX_PPM       = 5000.0;
    public static final double BATTERY_KWH       = 10.0;
    public static final double O2_TANK_KG        = 40.0;
    public static final double PPFD_MAX          = 600.0;  // µmol/m²/s at full light

    // ── Conversions ──────────────────────────────────────────────────────────
    public static double waterL(double v)      { return v * WATER_TANK_L; }
    public static double ec(double v)          { return v * EC_MAX_MS_CM; }
    public static double o2Pct(double v)       { return O2_MIN_PCT + v * O2_RANGE_PCT; }
    public static double co2Ppm(double v)      { return v * CO2_MAX_PPM; }
    public static double batteryKWh(double v)  { return v * BATTERY_KWH; }
    public static double o2TankKg(double v)    { return v * O2_TANK_KG; }
    public static double ppfd(double v)        { return v * PPFD_MAX; }

    /** Inverse of {@link #o2Pct}: the engine value for a given cabin O₂ percentage. */
    public static double o2FromPct(double pct) { return (pct - O2_MIN_PCT) / O2_RANGE_PCT; }
    public static double co2FromPpm(double p)  { return p / CO2_MAX_PPM; }

    // ── Formatting ───────────────────────────────────────────────────────────
    public static String water(double v)   { return String.format("%.0f L", waterL(v)); }
    public static String nutrients(double v){ return String.format("%.1f mS/cm", ec(v)); }
    public static String o2(double v)      { return String.format("%.1f%%", o2Pct(v)); }
    public static String co2(double v)     { return String.format("%,.0f ppm", co2Ppm(v)); }
    public static String battery(double v) { return String.format("%.1f kWh", batteryKWh(v)); }
    public static String o2Tank(double v)  { return String.format("%.0f kg", o2TankKg(v)); }
    public static String light(double v)   { return String.format("%.0f µmol/m²/s", ppfd(v)); }
    public static String pct(double v)     { return String.format("%.0f%%", v * 100); }
}
