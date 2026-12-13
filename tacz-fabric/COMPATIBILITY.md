# Compatibility & Known Limitations — TACZ Fabric 26.4

## Verified Compatibility
- Minecraft `26.4` (unobfuscated, Java 25)
- Fabric Loader `0.20.1`
- Fabric API `0.169.3+26.4`
- Fully compatible alongside **Create Aeronautics Fabric 26.4** (zero conflicting mixins or registry IDs).

## Known Limitations
1. **3D Bedrock/GLTF Skeletal Viewmodels & Lua State Scripts**: Upstream TACZ relies on `SimpleBedrockModel` + embedded LuaJ scripts for custom 3D bone-animated first-person viewmodels and stencil PiP scopes. This standalone 26.4 port implements the full gameplay state machine (`WeaponAnimationStateMachine`), ADS reticle overlay, recoil, and clean-room item models without bundling SimpleBedrockModel or LuaJ.
2. **Default Gunpack Assets Excluded by License**: Original CC BY-NC-ND 4.0 gunpack assets are excluded; clean-room assets and an external gunpack JSON loader are provided instead.
3. **Interactive Client Runtime**: Full compilation, JAR packaging, and JUnit 5 system tests are verified; interactive GPU rendering requires launching Minecraft 26.4 on a desktop display.
