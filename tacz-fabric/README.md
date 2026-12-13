# Timeless and Classics Zero (TACZ) Fabric (Minecraft 26.4)

> **Unofficial Community Reconstruction & Fabric 26.4 Port**  
> This repository is an independent Fabric 26.4 reconstruction of **Timeless and Classics Zero (TACZ)** (`MCModderAnchor/TACZ`). It is **not** an official release of the TACZ development team.

## Overview

TACZ Fabric reconstructs the core firearm framework, kinetic ballistics, recoil curves, magazine + closed-bolt chamber mechanics, modular attachment modifier stacking, animation state machine, tactical HUD/ADS scope overlay, and lenient TACZ JSON gunpack loader natively on **Minecraft Java Edition 26.4** + **Fabric Loader 0.20.1** + **Fabric API 0.169.3+26.4** (Java 25).

### Implemented Subsystems
- **Weapon Framework & Gunpack Loader (`com.tacz.fabric.weapon`)**: 6 built-in clean-room weapons (`AK-47`, `M4A1`, `Glock 17`, `AI AWP`, `MP5A5`, `M870`) plus automatic external TACZ-format `*_data.json` gunpack loader (`config/tacz_fabric/custom/`) with lenient `//` comment support.
- **Firearm State Machine (`com.tacz.fabric.firearm`)**: Closed-bolt `+1` chamber mechanics, open-bolt & manual-action bolt cycling, `SEMI`/`AUTO`/`BURST` fire mode cycling, tactical vs. empty reloads, ADS interpolation, inspection, and server-authoritative inventory ammo consumption.
- **Kinetic Ballistics (`com.tacz.fabric.projectile`)**: High-velocity swept per-tick raycast `KineticBulletEntity` with gravity drop, air drag, piecewise distance-damage falloff, headshot multipliers, armor penetration, and entity piercing.
- **Modular Attachments (`com.tacz.fabric.attachment`)**: 8 attachments across 6 slots (`SCOPE`, `MUZZLE`, `STOCK`, `GRIP`, `EXTENDED_MAG`, `LASER`) with dynamic `ComputedWeaponStats` aggregation.
- **Recoil, Animation & Tactical HUD (`com.tacz.fabric.animation`, `com.tacz.fabric.client`)**: Damped camera recoil kick, `WeaponAnimationStateMachine`, tactical ammo/fire-mode/reload HUD, and ADS reflex/magnified scope reticle via `HudElementRegistry`.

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
