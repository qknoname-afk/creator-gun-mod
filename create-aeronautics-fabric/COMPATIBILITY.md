# Compatibility & Known Limitations — Create Aeronautics Fabric 26.4

## Verified Compatibility
- Minecraft `26.4` (unobfuscated, Java 25)
- Fabric Loader `0.20.1`
- Fabric API `0.169.3+26.4`
- Fully compatible alongside **TACZ Fabric 26.4** (zero shared mixins or registry ID collisions).

## Known Limitations
1. **No Sub-Level Chunk Redstone/BlockEntity Ticking While Assembled**: Because Sable's deep dimension-level sub-level engine is not yet ported to MC 26.4, assembled contraptions operate as single rigid-body `ContraptionEntity` instances with functional role simulation (burners, envelopes, propellers, levitite, wheels, shafts) rather than full ticking sub-worlds.
2. **Clean-Room Assets Only**: Original Create Aeronautics 3D partial models and textures are ARR and excluded by license; clean-room block/item assets are bundled instead.
3. **Interactive Client Runtime**: Full headless compilation, JAR packaging, and JUnit 5 simulation tests are verified; interactive GPU rendering requires launching Minecraft 26.4 on a desktop display.
