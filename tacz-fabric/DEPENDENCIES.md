# Dependencies — TACZ Fabric 26.4

| Dependency | Version | Scope | Notes |
| --- | --- | --- | --- |
| Minecraft Java Edition | `26.4` | Runtime | Unobfuscated Java 25 release |
| Fabric Loader | `>=0.20.1` | Runtime | Verified via Fabric Meta API |
| Fabric API | `0.169.3+26.4` | Runtime | Networking, HUD, KeyMapping, Lifecycle, CreativeModeTab |
| Fabric Loom | `1.19.7` (`1.19-SNAPSHOT`) | Build | Gradle 9.8.2 compatible |
| JUnit Jupiter | `5.11.4` | Test | Automated firearm, ballistics, and gunpack tests |

## Replaced Original Dependencies
- **NeoForge / Forge** -> Replaced by Fabric Loader 0.20.1 + Fabric API 0.169.3+26.4.
- **SimpleBedrockModel / LuaJ** -> Replaced by native Java `WeaponAnimationStateMachine` and Fabric/MC 26.4 item & HUD rendering.
