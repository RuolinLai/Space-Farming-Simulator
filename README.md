# 🚀 Space Farm Simulator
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
- **Automation Level** — aggressiveness of automatic resupply
- **Risk Tolerance** — alert trigger threshold

### Screen 2 — Control Room

The main real-time simulation interface, divided into three columns.

**Left Column: Resource Management**
- 4 vertical gauges: Water / Nutrients / O₂ / CO₂
- Manual controls: add water, fertilize, vent CO₂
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

## System Coupling

```
Plant photosynthesis: consumes CO₂ + H₂O + nutrients → produces O₂ + growth
Pump failure → stops water/nutrient supply → plants stop growing
Circulation failure → O₂ cannot be recycled → risk of low oxygen in cabin
CO₂ too low → plants starve → growth stops
O₂ too high → fire risk
During eclipse → relies on battery → artificial lighting weakens → photosynthesis rate drops
```

## Random Events

| Event | Effect |
|------|------|
| ☢️ Solar Flare | Radiation rises, crops are stressed, equipment ages faster |
| 💥 Micrometeorite | Randomly damages a piece of equipment |
| 📡 Earth Comms Delay | Simulates supply delay |
| 🫁 CO₂ Spike | CO₂ spikes suddenly, circulator partially fails |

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
└── ControlRoomScreen.java    — Screen 2
```

## License

Not specified.