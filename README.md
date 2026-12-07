# TerraChem (地境化工)

A near-future light sci-fi industrial chemistry mod for **Minecraft 1.21.1 (NeoForge)** built around **continuous supply-and-demand throughput**, **orbital contracts**, and deep integration with **vanilla Minecraft biomes, crops, dimensions, and redstone**.

## Features (MVP 0.1)
- **Biome-Aware Water & Resource Stratification**: `Industrial Extraction Pump` extracts **Brine** in Ocean/Beach biomes and **Fresh Water** elsewhere.
- **Hardcore Chemical Chain with Byproducts**:
  - `Pyrolysis Reactor` (2x speed in the Nether): Coal → Metallurgical Coke + Crude Tar; Logs → Charcoal + Crude Tar; Iron Ingot + Crude Tar → Industrial Steel Ingot.
  - `Fractionation Column` (2x speed in cold/snowy biomes): Crude Tar → Synthetic Fuel Cell + Heavy Bitumen; Bio-Ethanol → Synthetic Fuel Cell.
  - `Biochemical Fermenter`: Sugar Cane + Water → Bio-Ethanol; Vanilla Crops + Water → Nutrient Solution + Sealed Nutrient Pack.
- **Continuous Flow Supply & Demand**:
  - `Outpost Supply Terminal`: Consumes steady rates of Fuel and Nutrient Solution to grow Outpost Prosperity and generate Research Data (RD), emitting vanilla Redstone Comparator deficit signals.
  - `Orbital Cargo Launch Pad`: Closed whitelist of TerraChem processed goods, automated cargo launches, active Orbital Contracts, Orbital Drop receiving bay, and Redstone demand signals.
  - `Orbital Telex Terminal`: Retro-CRT interface for live telemetry, switching contracts, ordering Precision Control Core drops, and unlocking the Tier II Acid-Alkali Patent.

## Building from Source
Requires **Java 21**.

```bash
./gradlew build
```

Output JAR: `build/libs/terrachem-0.1.0.jar`
