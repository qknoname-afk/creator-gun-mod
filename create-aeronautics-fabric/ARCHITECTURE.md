# Architecture & Source Comparison — Create Aeronautics Fabric 26.4

## Source Comparison Report
| Item | Official Upstream | Fabric 26.4 Reconstruction |
| --- | --- | --- |
| Modrinth Slug | `create-aeronautics` (latest: `1.3.3` for MC 1.21.1 NeoForge) | Standalone Fabric 26.4 (`1.3.3+fabric.26.4`) |
| GitHub Repo | `Creators-of-Aeronautics/Simulated-Project` (`main`) | Independent Fabric 26.4 repo |
| Code License | MIT | MIT (copyright preserved) |
| Assets License | **All Rights Reserved (ARR)** | Clean-room CC0-1.0 assets + optional local personal-use extractor |
| Hard Dependencies | NeoForge 1.21.1, Create, Sable (Rapier) | **None** beyond Fabric Loader 0.20.1 + Fabric API 0.169.3+26.4 |

### Why Standalone Reconstruction Was Required
Modrinth API verification confirmed **zero** releases of `create`, `create-fabric`, or `sable` exist for Minecraft 26.4 Fabric. Therefore, the rigid-body solver, sub-level block contraption entity, kinetic SU network, and rendering pipeline were reconstructed natively on Fabric 26.4 APIs.

## Package Layout
- `dev.aeronautics.fabric.physics`: `RigidBodyState`, `MassProperties`
- `dev.aeronautics.fabric.aerodynamics`: `BalloonVolumeSolver`, `AerodynamicModel`
- `dev.aeronautics.fabric.propulsion`: `PropellerPhysics`, `WheelPhysics`, `KineticPowerNetwork`
- `dev.aeronautics.fabric.contraptions`: `ContraptionBlueprint`, `ContraptionAssembler`
- `dev.aeronautics.fabric.entities`: `ContraptionEntity`
- `dev.aeronautics.fabric.blocks` / `items`: `PhysicsAssemblerBlock`, `WrenchItem`, 14 aerospace/offroad blocks
- `dev.aeronautics.fabric.networking`: `AeroNetworking` (`PayloadTypeRegistry.serverboundPlay`)
- `dev.aeronautics.fabric.client`: `ContraptionEntityRenderer` (`BuiltInClientRegistries.ENTITY_RENDERER`), `AeroHudOverlay` (`HudElementRegistry`)
