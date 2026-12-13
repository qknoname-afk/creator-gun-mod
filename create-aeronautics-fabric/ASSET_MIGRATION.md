# Asset Migration Report — Create Aeronautics Fabric 26.4

## License Audit Outcome
The official repository `Creators-of-Aeronautics/Simulated-Project/LICENSE.md` explicitly states:
- **Source Code**: MIT License
- **Assets** (`./aeronautics/common/src/main/resources/assets/`, `./simulated/common/src/main/resources/assets/`, `./offroad/common/src/main/resources/assets/`): **All Rights Reserved (ARR)**.

Because ARR prohibits redistribution, **0 original ARR assets are redistributed** in this repository or its compiled JAR.

## Asset Inventory Summary
| Category | Original ARR Count (Modrinth 1.3.3) | Status in This Repo |
| --- | ---: | --- |
| Block & Item Textures (`.png`) | 334 | Excluded (ARR) -> **16 clean-room procedural 16x16 PNGs generated** |
| Block & Item Models (`.json`) | 605 | Excluded (ARR) -> **14 blockstates + 14 block models + 16 item models + 16 MC 26.4 `items/*.json` generated** |
| Sounds (`.ogg`) | 107 | Excluded (ARR) -> Uses vanilla Minecraft sound events |
| Localization (`en_us.json`) | 3 modules | Clean-room `assets/create_aeronautics/lang/en_us.json` |

## Optional Personal-Use Asset Overlay
Users who have legally downloaded `create-aeronautics-bundled-1.21.1-1.3.3.jar` from Modrinth can generate a local Minecraft 26.4 Resource Pack for personal use via:
```powershell
.\scripts\import-original-assets.ps1 -OfficialJarPath "path\to\create-aeronautics-bundled-1.21.1-1.3.3.jar"
```
