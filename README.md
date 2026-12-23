# Nine Heavens Pagoda (เจดีย์มหาเทพผนึกเก้าสวรรค์)
**GAMMA STUDIO — Minecraft Java Edition 1.21.1 (Fabric + GeckoLib 4)**

An ancient Chinese Xianxia celestial sealing artifact featuring a real-time 45-second colossal pagoda ultimate (`0.35` -> `2,000` -> `0.35` blocks), nine articulated orbiting golden celestial dragons, octagonal lotus seals, golden chains, multiplayer synchronization, and Thai/English localization.

> **Honest Build & Verification Notice:** This archive is a **complete buildable source project (`nineheavenspagoda-source.zip`)**. Because the generation environment lacked `javac` and `gradle`, **no pre-compiled `.jar` is included**, and Gradle compilation plus in-game Minecraft runtime/shader/multiplayer testing **have not yet been executed**. A ready-to-run GitHub Actions workflow (`.github/workflows/build.yml`) is included to compile the real `.jar` with JDK 21 and Gradle 8.10.2.

## Features Implemented
- **Artifact (`nineheavenspagoda:nine_heavens_pagoda`)**: Epic, unbreakable, fireproof, stack size 1, GeckoLib 3D animated held item with emissive amber lattice windows & lavender crystal (`AutoGlowingGeoLayer`), plus passive **Celestial Protection** (Resistance II, Fire Resistance, Slow Falling when falling).
- **Divine Suppression (LMB)**: Mini pagoda projectile arc -> descends above target -> `80 HP` magic-free player-attributed damage in `8`-block radius, Slowness II & Weakness II for 5s, `3s` cooldown, zero block destruction.
- **Heavenly Barrier (RMB)**: `6`-block radius golden octagonal dome lasting `10s`, `20s` cooldown, destroys incoming hostile projectiles, repels hostile mobs outward, allows friendly players inside.
- **Spiritual Capture & Release (Shift + RMB)**: Stores up to `9` ordinary hostile mobs via validated `DataComponentTypes.CUSTOM_DATA` NBT (atomic discard after save, UUID stripped to prevent duplication), grants `+10` Spiritual Energy per capture, and opens a custom 9-slot Release / Release All GUI when Shift + Right-Clicking air/blocks.
- **Ultimate — Nine Heavens — Absolute Seal (`Left Ctrl + LMB + RMB`, 200ms chord tolerance)**:
  - Server-authoritative 6-phase, 900-tick (45.0s at 20 TPS) state machine with preview modes, late-join sync, death/disconnect/world-change/shutdown recovery, and one-time damage application at tick `728` (`36.4s`, synced with `"ผนึก!"`).
  - Camera-relative scaled-space world renderer (`near=0.5, far=16000`) preventing render-distance clipping and floating-point jitter.
  - Procedural 1024x1024 painted atlas + glowmask, sealing formations, sky vortex, chain links, beam core, energy ribbons, lotus petals.
  - Real Bedrock/GeckoLib geometry (`pagoda_lod0.geo.json` = 1,549 cuboids / 88 bones, `lod1` = 443, `lod2` = 127, `celestial_dragon.geo.json` = 77 cuboids / 23 bones) + editable `.bbmodel` files in `models_source/`.
  - Player arm/shoulder/head pose animation keeping the player's actual skin, hair, armor, and cosmetic layers intact.
  - **Hold ESC (1s)** safe skip to result with zero duplicate damage/loot/XP.
- **Admin & Preview Commands**:
  - `/pagoda give`
  - `/pagoda energy set <0-100>`
  - `/pagoda cooldown reset`
  - `/pagoda ultimate`
  - `/pagoda preview`
  - `/pagoda preview_phase <1-6>`
  - `/pagoda cancel`
  - `/pagoda debug`
  - `/pagoda reload`
- **Localization**: Complete English (`en_us.json`) and Thai (`th_th.json`).
- **Crafting**: Primary Dragon Egg recipe + optional built-in server-friendly `alt_recipe` datapack (Amethyst Block instead of Dragon Egg).

## Quick Build via GitHub Actions (Recommended)
1. Push this extracted folder to a GitHub repository.
2. Open the **Actions** tab and run **Build Nine Heavens Pagoda** (or push to `main`).
3. Download the compiled artifact `nineheavenspagoda-fabric-1.21.1` containing `nineheavenspagoda-1.0.0.jar`.

## Local Build Requirements
- JDK 21 (Temurin / Adoptium)
- Gradle 8.10.2+ (or run `gradle wrapper` once to generate `gradle-wrapper.jar`, which is omitted from source zip)
- Run: `gradle clean build`
- Output JAR: `build/libs/nineheavenspagoda-1.0.0.jar`

## Dependencies
- Minecraft Java Edition `1.21.1`
- Fabric Loader `>=0.16.0` (built against `0.16.9`)
- Fabric API `0.107.0+1.21.1`
- GeckoLib Fabric `4.7` (`geckolib-fabric-1.21.1:4.7`, Maven: `https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/`)
