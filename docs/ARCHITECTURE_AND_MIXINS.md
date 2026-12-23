# Architecture & Isolated Mixin Documentation

## Split Source Set Layout
- `src/main/java` — Server-authoritative logic, items, DataComponents, abilities, commands, networking, config, and Ultimate state machine. **Zero client imports.**
- `src/client/java` — GeckoLib held item model/renderer, custom cached `.geo.json` colossal renderer, VFX primitives, camera choreography, HUD overlay, GUI screen, input chord handler, audio director, and 6 isolated client mixins.

## Isolated Client Mixins (`nineheavenspagoda.client.mixins.json`)
There are **zero server Mixins**. Server-side movement locking, damage immunity, and interaction cancellation use Fabric API events and server tick logic.

1. **`CameraMixin`** (`net.minecraft.client.render.Camera#update` TAIL)
   - Forces `thirdPerson = true` and applies cinematic position/yaw/pitch + configurable shake **only** when `CinematicCameraController.isActive()`.
2. **`GameRendererMixin`** (`net.minecraft.client.render.GameRenderer#getFov` RETURN)
   - Applies temporary FOV curve offsets during the cinematic without mutating the player's saved `GameOptions.fov`.
3. **`InGameHudMixin`** (`net.minecraft.client.gui.hud.InGameHud#render` HEAD)
   - Hides standard HUD elements during active cinematic playback and delegates straight to `CinematicHudOverlay.renderCinematicOverlay(...)` (letterbox, subtitles, Hold ESC progress, reduced-flash-aware climax bloom).
4. **`BipedEntityModelMixin`** (`net.minecraft.client.render.entity.model.BipedEntityModel#setAngles` TAIL)
   - Poses the caster's right shoulder/arm, left arm poise, torso, and head/hat naturally across all 6 phases while keeping the player's actual skin, hair, armor, cape, and compatible cosmetics.
5. **`EntityLookMixin`** (`net.minecraft.entity.Entity#changeLookDirection` HEAD)
   - Cancels mouse look delta strictly for `ClientPlayerEntity` while `CinematicCameraController.isCameraLocked()`.
6. **`KeyboardInputMixin`** (`net.minecraft.client.input.KeyboardInput#tick` TAIL)
   - Zeroes movement/jump/sneak inputs cleanly without touching keybinding config.

## Performance & Sodium/Iris Safety
- `PagodaWorldRenderer` saves/restores `RenderSystem.getProjectionMatrix()`, blend mode, depth mask, cull state, and shader color in a `finally` block.
- Uses `near=0.5, far=16000.0` camera-relative projection for the colossal 2,000-block pagoda so depth stays crisp beyond vanilla render distance.
- Dynamic LOD switching (`pagoda_lod0.geo.json` -> `lod1` -> `lod2`) and dragon count throttling (`9` -> `5` -> `0`) based on `ModConfig.GraphicsPreset` and smoothed frame time.
