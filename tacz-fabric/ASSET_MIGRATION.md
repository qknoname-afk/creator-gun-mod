# Asset Migration Report — TACZ Fabric 26.4

## License Audit Outcome
The official repository `MCModderAnchor/TACZ/readme.md` specifies:
- **Source Code**: GNU GPL v3.0
- **Assets & Default Gunpack**: **CC BY-NC-ND 4.0** (Creative Commons Attribution-NonCommercial-NoDerivatives 4.0).

To strictly respect the **NoDerivatives (ND)** and **NonCommercial (NC)** terms, **0 original CC BY-NC-ND gunpack textures, models, or audio files are redistributed** in this repository or its compiled JAR.

## Asset Inventory Summary
| Category | Original Gunpack Count (1.2.0-hotfix2) | Status in This Repo |
| --- | ---: | --- |
| Textures (`.png`) | 1,079 | Excluded (CC BY-NC-ND) -> **20 clean-room procedural 16x16 PNGs generated** |
| Models / Bedrock Geo (`.json`) | 310 | Excluded (CC BY-NC-ND) -> **1 blockstate + 1 block model + 20 item models + 20 MC 26.4 `items/*.json` generated** |
| Sounds (`.ogg`) | 1,712 | Excluded (CC BY-NC-ND) -> Uses vanilla Minecraft sound events with pitch/volume suppression |
| Gunpack Data (`*_data.json`) | 72 | Clean-room balanced definitions for 6 archetypes + **external TACZ gunpack loader** |

## Loading External TACZ Gunpacks
Place any TACZ-compatible `*_data.json` gunpack files into:
```
.minecraft/config/tacz_fabric/custom/
```
`GunpackLoader` automatically parses lenient TACZ JSON (including `//` line comments) at startup.
