# Space Farm Simulator
### Closed-Loop Agriculture Module — Space Edition

## Overview

Space Farm Simulator is a closed-loop space agriculture system simulator. It models the real system management required to maintain a hydroponic farm aboard a space station. Players design a mission, manage resources, monitor crop growth, respond to equipment failures and random events, and keep the habitat's life-support systems stable.

## How to Run

**Requirements:** JDK 17 or later

**Linux / macOS:**
```bash
chmod +x run.sh
./run.sh
```

**Windows:**
```
Double-click run.bat
or run in the command line: run.bat
```

**Manual compile:**
```bash
mkdir out
javac -d out -sourcepath src src/spacefarm/SpaceFarmSimulator.java
java -cp out spacefarm.SpaceFarmSimulator
```

## Screens

### Screen 1 — Mission Design

Configure your space farm strategy here:

- **Crop Selection** — 6 crop types, each with different water/nutrient consumption and oxygen output
- **Plant Count** — number of hydroponic slots (5–80 plants)
- **Growth Speed** — growth rate multiplier
- **Resource Efficiency** — water/nutrient recycling efficiency
- **Automation Level** — how fast water/nutrients are topped up automatically (below 10% = off)
- **Risk Tolerance** — how low resources may fall before automation refills them

### Screen 2 — Control Room

The main real-time simulation interface, divided into three columns.

**Left Column: Resource Management**
- 4 vertical gauges: Water / Nutrients / O₂ / CO₂
- Manual controls: add water, dose nutrients, collect O₂, vent CO₂
- Real-time telemetry sparklines

**Center Column: Core Systems**
- Hydroponics module visualization (plants change as they grow)
- Orbital Light Cycle — simulates flight around Earth
- Temperature and lighting status

**Right Column: Equipment & Alerts**
- Three system health bars: Pump / Air Circulation / Lighting
- One-click repair button (turns red when faulty)
- Battery energy storage status
- Three-level life support alert system (GREEN / YELLOW / RED)
- Mission event log

## How It Works

> In the game, press **How to Play** (top right of Mission Design, bottom right of the Control Room) for the full guide. The simulation pauses while the guide is open.

### The closed loop

```
Crew      : O₂ → CO₂                                  (always)
Plants    : CO₂ + water + nutrients + light → O₂ + food (photosynthesis)
Recycler  : scrubs CO₂, recovers some O₂, runs the cooling loop
Pump      : carries water/nutrient solution from the tank to the roots
Lights    : solar-powered in sunlight, battery-powered (75%) in eclipse
```

### Crop health and growth

Every tick each environmental factor produces a stress multiplier (1.0 = fine). Crop health drifts toward their product; growth only happens while health > 30%. At 100% growth the crop is harvested automatically (yield = health × plant count). Health below 5% kills the crop.

| Factor | Hurts the plants when… |
|---|---|
| Water / nutrients | below the stress threshold (~22%, lower for hardier crops) |
| Pump | worn, or failed (roots cut off even if the tank is full) |
| Temperature | outside 18–27 °C (badly outside 15–30 °C) |
| CO₂ | below 10% (starvation) or above 80% (toxic) |
| O₂ | above 85% (photorespiration) or below 10% |
| Light | below 20% (failed lights or flat battery during eclipse) |
| Solar flare | while active |

### What the player does

| Situation | Action |
|---|---|
| O₂ above ~80% | **Collect Oxygen** – stores it in the reserve tanks (vents overboard if full). Tanks release O₂ automatically below 25%. |
| CO₂ rising | **Vent CO₂**; if it keeps rising, repair the recycler |
| Water / nutrients low | **Refill Water / Dose Nutrients** (automation also tops them up) |
| Device below ~40% or failed | **Repair** – broken devices come back at 70%, working ones gain 30% |
| Cabin overheating | Repair the recycler (it runs the cooling loop) |

### Orbit and power

One orbit takes 36 s: 60% in sunlight (lights at full power, battery charging) and 40% in Earth's shadow (lights on battery at 75%). Battery drain grows with plant count, so very large farms can run the battery flat before sunrise.

### Random events

| Event | Effect |
|------|------|
| Solar Flare | 15 s: plants stressed, devices wear 3× faster, cabin warms |
| Micrometeorite | One device loses 30% health |
| Earth Comms Delay | 30 s: manual refills give 8% instead of 20% |
| CO₂ Spike | CO₂ jumps by 15% |

## File Structure

```
src/spacefarm/
├── SpaceFarmSimulator.java   — Entry point
├── Theme.java                — Color/font constants
├── CropType.java             — Crop enum (6 crops)
├── MissionConfig.java        — Mission parameters
├── SimulationEngine.java     — Core simulation engine (physics + random events)
├── AlertSystem.java          — Three-level alert system
├── GaugePanel.java           — Gauge component
├── SparklinePanel.java       — Historical line chart component
├── OrbitalClockPanel.java    — Orbital clock visualization
├── CropVisualPanel.java      — Plant growth visualization
├── MissionDesignScreen.java  — Screen 1
├── ControlRoomScreen.java    — Screen 2
├── GuideDialog.java          — In-game "How to Play" guide
├── UiKit.java                — Self-painted dark-theme components (buttons, sliders, cards)
└── Icons.java                — Vector icons drawn with Java2D
```

## License

Not specified.