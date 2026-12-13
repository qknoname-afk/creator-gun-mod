# Architecture & Source Comparison — TACZ Fabric 26.4

## Source Comparison Report
| Item | Official Upstream | Fabric 26.4 Reconstruction |
| --- | --- | --- |
| Modrinth Slug | `timeless-and-classics-zero` (latest: `1.2.0-hotfix2` for MC 1.21.1 NeoForge) | Standalone Fabric 26.4 (`1.2.0+fabric.26.4`) |
| GitHub Repo | `MCModderAnchor/TACZ` (branches: `1.18.2`, `1.19.2`, `1.20.1`, `1.21.1`) | Independent Fabric 26.4 repo |
| Code License | GNU GPL v3.0 | GNU GPL v3.0 (preserved) |
| Assets License | **CC BY-NC-ND 4.0** (NoDerivatives / NonCommercial) | Clean-room CC0-1.0 assets + runtime TACZ gunpack loader |
| Hard Dependencies | NeoForge/Forge, SimpleBedrockModel | **None** beyond Fabric Loader 0.20.1 + Fabric API 0.169.3+26.4 |

## Package Layout
- `com.tacz.fabric.weapon`: `WeaponDefinition`, `FireMode`, `BoltType`, `GunpackLoader`, `ModernKineticGunItem`
- `com.tacz.fabric.firearm`: `FirearmState`, `RecoilEngine`, `ShooterStateManager`
- `com.tacz.fabric.projectile`: `BallisticsMath`, `KineticBulletEntity`
- `com.tacz.fabric.attachment`: `AttachmentSlot`, `AttachmentDefinition`, `ComputedWeaponStats`, `AttachmentItem`
- `com.tacz.fabric.ammunition`: `AmmoItem`
- `com.tacz.fabric.animation`: `WeaponAnimationStateMachine`
- `com.tacz.fabric.networking`: `TaczNetworking` (C2S `WeaponActionPayload`, S2C `WeaponSyncPayload`)
- `com.tacz.fabric.client`: `KineticBulletRenderer`, `TaczHudOverlay`, `TaczFabricClient`
