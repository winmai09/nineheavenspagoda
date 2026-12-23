# Audio Replacement Guide

No empty or fake `.ogg` files are included in this archive. All 16 sound events in `assets/nineheavenspagoda/sounds.json` are mapped to **valid vanilla Minecraft fallback sounds** so the mod runs cleanly out of the box with zero audio errors.

To install custom Xianxia voice lines, orchestral music, bronze bells, and dragon roars:

1. Convert your custom audio files to **Ogg Vorbis (`.ogg`), mono for 3D positional SFX / stereo for music, 44.1kHz**.
2. Place them inside:
   `src/main/resources/assets/nineheavenspagoda/sounds/` (or inside a Resource Pack using the exact same path!).
3. Update `assets/nineheavenspagoda/sounds.json` to reference your filenames (without `.ogg`):
   ```json
   "voice_seal_thai": {
     "sounds": [{ "name": "nineheavenspagoda:voice_seal_thai", "stream": true }]
   }
   ```

### Registered Sound Event IDs
| Event ID | Purpose | Timeline Cue |
|---|---|---|
| `pagoda_summon` | Crystal materialize chime | 0.2s |
| `pagoda_float` | Gentle hovering hum | 5.2s |
| `pagoda_expand` | Deep monumental expansion rumble | 12.2s, 17.0s |
| `pagoda_bell_01` | Deep bronze bell (Floors 1-3, Finale) | 22.2s-23.6s, 44.4s |
| `pagoda_bell_02` | Mid bronze bell (Floors 4-6) | 24.4s-25.8s |
| `pagoda_bell_03` | High bronze bell (Floors 7-9, Phase 1) | 3.0s, 26.5s-28.0s |
| `celestial_wind` | Swirling heavenly wind | 8.5s |
| `cloud_opening` | Thunder/cloud parting | 9.6s |
| `dragon_roar` | Celestial golden dragon roars | 23.8s, 28.5s |
| `formation_activate` | Sealing formation ignition | 26.8s |
| `sealing_charge` | Energy convergence buildup | 33.4s |
| `sealing_impact` | Climax absolute seal boom | 36.35s |
| `sealing_chains` | Descending divine chains | 35.1s |
| `pagoda_return` | Descending chime/return | 38.5s |
| `ultimate_music` | Orchestral Chinese Xianxia score (stops at 30.2s) | 0.1s-30.2s |
| `voice_seal_thai` | Thai voice: `"ใต้หล้านี้... ผู้ใดจะหลุดพ้นจากบัญชาข้า... ผนึก!"` | 31.2s (sync word `"ผนึก!"` to ~36.3s) |
