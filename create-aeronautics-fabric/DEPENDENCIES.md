# Dependencies — Create Aeronautics Fabric 26.4

| Dependency | Version | Scope | Notes |
| --- | --- | --- | --- |
| Minecraft Java Edition | `26.4` | Runtime | Unobfuscated Java 25 release |
| Fabric Loader | `>=0.20.1` | Runtime | Verified via Fabric Meta API |
| Fabric API | `0.169.3+26.4` | Runtime | Networking, HUD, KeyMapping, CreativeModeTab |
| Fabric Loom | `1.19.7` (`1.19-SNAPSHOT`) | Build | Gradle 9.8.2 compatible |
| JUnit Jupiter | `5.11.4` | Test | Automated physics & blueprint verification |

## Replaced Original Dependencies
- **NeoForge 1.21.1** -> Replaced by Fabric Loader 0.20.1 + Fabric API 0.169.3+26.4.
- **Sable / Rapier** -> Replaced by native 6-DOF `RigidBodyState` + `MassProperties` + collision impulse solver.
- **Create / Registrate / Flywheel** -> Replaced by native Fabric registries, `KineticPowerNetwork`, and MC 26.4 `MovingBlockRenderState`.
