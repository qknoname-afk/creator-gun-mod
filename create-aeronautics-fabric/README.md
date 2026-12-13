# Create Aeronautics Fabric (Minecraft 26.4)

> **Unofficial Community Reconstruction & Fabric 26.4 Port**  
> This repository is an independent Fabric 26.4 reconstruction of **Create Aeronautics** (`Creators-of-Aeronautics/Simulated-Project`). It is **not** an official release of The Simulated Team / Creators of Aeronautics.

## Overview

Create Aeronautics Fabric reconstructs the core vehicle, physics, aerodynamic, and mechanical systems of **Create Aeronautics** (`aeronautics`, `offroad`, `simulated`) natively on **Minecraft Java Edition 26.4** + **Fabric Loader 0.20.1** + **Fabric API 0.169.3+26.4** (Java 25), without requiring Forge, NeoForge, Create, or Sable at runtime.

### Implemented Subsystems
- **6-DOF Rigid-Body Physics (`dev.aeronautics.fabric.physics`)**: Quaternion orientation, parallel-axis inertia tensor, sub-stepped semi-implicit Euler integration, and Baumgarte + Coulomb friction collision impulse resolution.
- **Hot-Air Balloon Cavity & Thermodynamics (`dev.aeronautics.fabric.aerodynamics.BalloonVolumeSolver`)**: Flood-fill enclosed canopy detection, burner heat input, steam vent cooling, altitude density curve, and ideal-gas buoyant lift.
- **Aerodynamics (`dev.aeronautics.fabric.aerodynamics.AerodynamicModel`)**: Quadratic parasitic drag and cambered angle-of-attack wing lift.
- **Propulsion & Kinetic Power (`dev.aeronautics.fabric.propulsion`)**: Blade-element/disk-actuator thrust for Wooden, Andesite, Smart, and Gyroscopic Propellers; Offroad raycast spring-damper wheel suspension & tire traction; standalone Stress-Unit (SU) kinetic network.
- **Contraption Assembly & Persistence (`dev.aeronautics.fabric.contraptions`)**: BFS flood-fill block assembly via `PhysicsAssemblerBlock`, clean disassembly via `WrenchItem`, and MC 26.4 `ValueInput`/`ValueOutput` persistence.
- **3D Rendering & Flight Telemetry HUD (`dev.aeronautics.fabric.client`)**: `MovingBlockRenderState` + `SubmitNodeCollector` quaternion contraption renderer, live flight HUD (`HudElementRegistry`), and Fabric Networking C2S pilot controls.

## Documentation
- [ARCHITECTURE.md](ARCHITECTURE.md)
- [ASSET_MIGRATION.md](ASSET_MIGRATION.md)
- [BUILD.md](BUILD.md)
- [INSTALLATION.md](INSTALLATION.md)
- [DEPENDENCIES.md](DEPENDENCIES.md)
- [COMPATIBILITY.md](COMPATIBILITY.md)
- [TEST_REPORT.md](TEST_REPORT.md)
- [CHANGELOG.md](CHANGELOG.md)
- [LICENSE.md](LICENSE.md)
