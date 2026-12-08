# Space Farm Simulator
### Closed-Loop Agriculture Module — Space Edition

## Overview

Space Farm Simulator models a hydroponic farm aboard a space station. The plants and the crew share one sealed volume of air and water: the crew breathe O₂ and exhale CO₂, the plants do the opposite. Players design a mission, keep the life-support loop in balance, respond to equipment failures and random events, and try to grow as much food as possible before the mission ends.

## How to Run

**Requirements:** JDK 17 or later

**Windows:** double-click `run.bat`, or run it from the command line.

**Linux / macOS:**
```bash
chmod +x run.sh
./run.sh
```

**Manual compile:**
```bash
javac -encoding UTF-8 -d out -sourcepath src src/spacefarm/SpaceFarmSimulator.java
java -cp out spacefarm.SpaceFarmSimulator
```

**Tests** (no external libraries needed): `run-tests.bat` on Windows, `./run-tests.sh` on Linux / macOS.

### Runnable JAR

Build a single double-clickable file:

```bash
build-jar.bat          # Windows
./build-jar.sh         # Linux / macOS
# or, anywhere:  java tools/BuildJar.java
```

This creates `dist/SpaceFarm.jar`. Run it by double-clicking, or with:

```bash
java -jar dist/SpaceFarm.jar
```

Building needs a JDK 17+; running the JAR only needs Java 17+ (a JRE is enough).

## Screens

### Screen 1 — Mission Design

- **Crop Selection** — 6 crops with different water/nutrient use, O₂ output and stress resistance
- **Mission Length** — how many simulated days the crew must keep the farm running (5–40)
- **Plant Count** — number of hydroponic slots (5–80)
- **Growth Speed** — growth rate multiplier
- **Resource Efficiency** — water/nutrient recycling efficiency
- **Automation Level** — how fast water/nutrients are topped up automatically (below 10% = off)
- **Risk Tolerance** — how low resources may fall before automation refills them

### Screen 2 — Control Room

- **Top bar:** overall status (green / yellow / red), mission progress, pause and speed (1× / 2× / 4×)
- **Left:** resource gauges in real units, manual controls, telemetry history
- **Center:** plant visualisation, orbital light cycle, temperature / light / O₂ reserve
- **Right:** device health with repair buttons, battery, Life Support Monitor alerts, mission log

**Keyboard:** `Space` = pause / resume, `1` `2` `3` = speed 1× / 2× / 4×.

When the mission ends (time is up or the crop dies) a report shows the grade, food produced, average crop health, time spent on RED alert, and a tip for next time.

Press **How to Play** in either screen for the in-game guide, including the science behind the simulation.

## How It Works

### The closed loop

```
Crew      : O₂ → CO₂                                    (always)
Plants    : CO₂ + water + nutrients + light → O₂ + food  (photosynthesis)
Recycler  : scrubs CO₂, recovers some O₂, runs the cooling loop
Pump      : carries water/nutrient solution from the tank to the roots
Lights    : solar-powered in sunlight, battery-powered (dimmed to 75%) in eclipse
```

### Real units

The engine works with normalised 0–1 values; everything on screen is converted to physical units by `Units.java`:

| Quantity | Unit | Notes |
|---|---|---|
| Water | litres | 200 L reservoir |
| Nutrients | mS/cm (EC) | electrical conductivity of the nutrient solution |
| O₂ | % of cabin air | Earth air is 21%; above ~25% is a fire risk |
| CO₂ | ppm | growth saturates around 1,500 ppm; above ~4,000 ppm is toxic |
| Light | µmol/m²/s (PPFD) | light usable for photosynthesis |
| Battery | kWh | 10 kWh |
| O₂ reserve | kg | 40 kg tanks |

### Crop health and growth

Every tick each environmental factor produces a stress multiplier (1.0 = fine). Crop health drifts toward their product; growth only happens while health > 30%, and is slowed by low light and low CO₂. At 100% growth the crop is harvested automatically (yield = health × plant count). Health below 5% kills the crop.

| Factor | Hurts the plants when… |
|---|---|
| Water / nutrients | below the stress threshold (lower for hardier crops) |
| Pump | worn, or failed (roots cut off even if the tank is full) |
| Temperature | outside 18–27 °C (badly outside 15–30 °C) |
| CO₂ | below 200 ppm (starvation) or above 4,000 ppm (toxic) |
| O₂ | above ~25% (photorespiration) or below ~16% |
| Light | very low (failed lights or flat battery during eclipse) |
| Solar flare | while active |

### What the player does

| Situation | Action |
|---|---|
| O₂ above ~24.5% | **Collect O₂** – stores it in the reserve tanks (vents overboard if full). Tanks release O₂ automatically below 18%. |
| O₂ below ~18% | **Make O₂** – electrolysis splits water into O₂, using water and battery power |
| CO₂ rising | **Vent CO₂**; if it keeps rising, repair the recycler |
| Water / nutrients low | **Refill Water / Dose Nutrients** (automation also tops them up) |
| Device below ~40% or failed | **Repair** – broken devices come back at 70%, working ones gain 30% |
| Cabin overheating | Repair the recycler (it runs the cooling loop) |

### Orbit and power

One orbit takes 36 s (real ISS: ~90 min): 60% in sunlight (lights at full power, battery charging) and 40% in Earth's shadow (lights on battery). Battery drain grows with plant count, so very large farms can run the battery flat before sunrise.

### Grade

Grade = food produced compared with a perfectly run farm of the same size and growth speed (A ≥ 80%, B ≥ 65%, C ≥ 50%, D ≥ 35%). A dead crop is an F. Large, fast farms are often limited by CO₂: the crew can only breathe out so much.

### Random events

| Event | Effect |
|------|------|
| Solar Flare | 15 s: plants stressed, devices wear 3× faster, cabin warms |
| Micrometeorite | One device loses 30% health |
| Earth Comms Delay | 30 s: manual refills give 8% instead of 20% |
| CO₂ Spike | CO₂ jumps by 750 ppm |

## File Structure

```
src/spacefarm/
├── SpaceFarmSimulator.java   — Entry point
├── SimulationEngine.java     — Core simulation (closed loop, devices, events, score); no Swing dependency
├── MissionConfig.java        — Mission parameters
├── CropType.java             — Crop enum (6 crops)
├── AlertSystem.java          — Three-level alert system
├── Units.java                — Conversion from engine values to real units
├── MissionDesignScreen.java  — Screen 1
├── ControlRoomScreen.java    — Screen 2
├── MissionResultDialog.java  — End-of-mission report
├── GuideDialog.java          — In-game "How to Play" guide
├── GaugePanel.java           — Gauge component
├── SparklinePanel.java       — Telemetry history chart
├── OrbitalClockPanel.java    — Orbit visualisation
├── CropVisualPanel.java      — Plant growth visualisation
├── UiKit.java                — Self-painted dark-theme components (buttons, sliders, cards, scrolling)
├── Icons.java                — Vector icons drawn with Java2D
└── Theme.java                — Colours and fonts

test/spacefarm/
└── SimulationEngineTest.java — Tests for the simulation rules

tools/
└── BuildJar.java             — Builds dist/SpaceFarm.jar
```

## License

Not specified.
