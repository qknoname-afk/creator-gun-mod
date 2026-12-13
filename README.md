# Creator & Gun Mod — Fabric 26.4 Monorepo

Standalone Fabric 26.4 reconstructions of **Create Aeronautics** and **Timeless and Classics Zero (TACZ)** targeting **Minecraft Java Edition 26.4** (`Fabric Loader 0.20.1`, `Fabric API 0.169.3+26.4`, Java 25).

## Projects

1. **`create-aeronautics-fabric/`** — Standalone 6-DOF rigid-body contraption physics, enclosed-cavity hot-air balloon buoyancy, propellers, aerodynamic lift/drag, Offroad wheel suspension, kinetic SU network, 35 blocks + 9 items, and Fabric 26.4 rendering/HUD.
2. **`tacz-fabric/`** — Standalone firearm framework with 70 TACZ weapon definitions, swept-raycast kinetic ballistics, closed-bolt `+1` chamber mechanics, recoil engine, modular attachments, animation state machine, tactical HUD/ADS reticle, ballistic range target, and external TACZ gunpack loader.

## Building Both Mods

Requires **Java 25 JDK**:

```powershell
# Build Create Aeronautics Fabric 26.4
cd create-aeronautics-fabric
.\gradlew.bat build --no-daemon

# Build TACZ Fabric 26.4
cd ..\tacz-fabric
.\gradlew.bat build --no-daemon
```
