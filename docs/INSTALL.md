# Installation Guide

1. Install **Fabric Loader** (`>=0.16.0`) for **Minecraft Java Edition 1.21.1**.
2. Place required mods into your `mods/` folder:
   - `fabric-api` (`0.107.0+1.21.1` or newer for 1.21.1)
   - `geckolib-fabric-1.21.1` (`4.7` or compatible 4.6+)
   - `nineheavenspagoda-1.0.0.jar` (built via GitHub Actions or local `gradle build`)
3. Optional recommended compatibility mods:
   - **Sodium** / **Iris** (renderer saves & restores `ProjectionMatrix`, `Blend`, `DepthMask`, `Cull`, and `ShaderColor`)
   - **Figura** (caster model is posed via `BipedEntityModelMixin` without replacing the player entity)
4. Configuration is generated automatically at:
   `config/nineheavenspagoda.json`
   Reload in-game anytime using `/pagoda reload`.
5. **Alternative Recipe (No Dragon Egg)**:
   Set `"enableAlternativeRecipe": true` in `config/nineheavenspagoda.json` and restart, or enable the built-in pack **Nine Heavens Pagoda - Alternative Recipe** via `/datapack enable`.
