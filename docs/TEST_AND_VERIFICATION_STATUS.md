# Implementation, Static Audit & Test Status

## 1. Completed & Included in Source ZIP
- Complete Fabric 1.21.1 split-source project (`build.gradle`, `settings.gradle`, `gradle.properties`, `fabric.mod.json`, `.github/workflows/build.yml`).
- Genuine GeckoLib held-item integration (`GeoItem`, `SingletonGeoAnimatable`, `GeoItemRenderer`, `AutoGlowingGeoLayer`, `GeoModel`).
- Custom Bedrock `.geo.json` loader & hierarchical colossal world renderer (`GeoModelMesh`, `PagodaWorldRenderer`, `VfxPrimitives`).
- Procedural 1024x1024 textures + glowmasks + VFX PNGs (`pagoda_atlas.png`, `pagoda_atlas_glowmask.png`, `celestial_dragon.png`, `celestial_dragon_glowmask.png`, `sealing_formation_outer.png`, `sealing_formation_inner.png`, `sky_vortex.png`, `chain_link.png`, `beam_core.png`, `energy_ribbon.png`, `particle_glow.png`, `particle_petal.png`, `icon.png`).
- Editable Blockbench `.bbmodel` projects (`models_source/nine_heavens_pagoda_lod0.bbmodel`, `models_source/celestial_dragon.bbmodel`).
- Working GeckoLib animations (`pagoda.animation.json`, `celestial_dragon.animation.json`).
- Full server-authoritative Ultimate state machine (45.0s, 6 phases, one-time damage at tick 728, preview/preview_phase, Hold ESC skip, late-join sync, failure recovery).
- Complete crafting recipes (Dragon Egg + optional server-friendly Amethyst Block datapack).
- Working vanilla fallback `sounds.json` (16 events, zero invalid/empty `.ogg` files).
- English (`en_us.json`) and Thai (`th_th.json`) localizations.

## 2. Not Yet Executed (Requires JDK 21 + Gradle + Minecraft Client)
Because this build environment has no `javac`, `gradle`, or Minecraft runtime:
- `gradle clean build` compilation has **not** been executed here.
- `nineheavenspagoda-1.0.0.jar` is **not** pre-built or bundled (run `.github/workflows/build.yml` on GitHub Actions to generate it).
- Runtime verification needed in Minecraft 1.21.1 after building:
  - GeckoLib 4.7 API signature compatibility (`GeoRenderProvider`, `AutoGlowingGeoLayer`)
  - Sodium / Iris shader pipeline visual check (additive blend + depth interaction)
  - Figura avatar compatibility alongside `BipedEntityModelMixin`
  - Dedicated Server multiplayer smoke test (2+ players, late join mid-phase, disconnect recovery)
  - Visual alignment check of rotated lotus petals, curved roofs, dragon limbs, and hanging bells in Blockbench & in-game
  - Performance profiling under LOW / MEDIUM / HIGH / ULTRA presets
  - Replacement of vanilla fallback sounds with recorded Thai voice line & orchestral Xianxia `.ogg` tracks (optional)
