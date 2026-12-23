package com.gammastudio.nineheavenspagoda.client.audio;

import com.gammastudio.nineheavenspagoda.config.ModConfig;
import com.gammastudio.nineheavenspagoda.sound.ModSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;

/**
 * Coordinates all 16 audio cues across the exact 45-second timeline.
 * Automatically silences music/ambient right before the Phase 5 sealing decree
 * ("ใต้หล้านี้... ผู้ใดจะหลุดพ้นจากบัญชาข้า... ผนึก!").
 */
public final class CinematicAudioDirector {
    private static final Set<String> FIRED = new HashSet<>();
    private static SoundInstance activeMusic = null;

    private CinematicAudioDirector() {}

    public static void reset() {
        FIRED.clear();
        stopMusic();
    }

    public static void stopMusic() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (activeMusic != null && client.getSoundManager() != null) {
            client.getSoundManager().stop(activeMusic);
        }
        activeMusic = null;
    }

    public static void update(MinecraftClient client, Vec3d origin, float seconds) {
        if (client.player == null || client.getSoundManager() == null) return;
        ModConfig cfg = ModConfig.get();

        // Phase 1: Awakening
        once("music", seconds >= 0.1f, () -> {
            if (cfg.musicVolume > 0.01f) {
                activeMusic = new PositionedSoundInstance(
                    ModSounds.ULTIMATE_MUSIC.getId(), SoundCategory.MUSIC,
                    cfg.musicVolume * 0.7f, 0.95f,
                    SoundInstance.createRandom(), false, 0,
                    SoundInstance.AttenuationType.NONE, 0, 0, 0, true);
                client.getSoundManager().play(activeMusic);
            }
        });
        once("summon", seconds >= 0.2f, () -> play(client, ModSounds.PAGODA_SUMMON, origin, 0.95f * cfg.sfxVolume, 1.2f));
        once("bell_p1", seconds >= 3.0f, () -> play(client, ModSounds.PAGODA_BELL_03, origin, 0.75f * cfg.sfxVolume, 1.15f));

        // Phase 2: Command of Heaven
        once("float_p2", seconds >= 5.2f, () -> play(client, ModSounds.PAGODA_FLOAT, origin, 0.75f * cfg.sfxVolume, 1.1f));
        once("wind_p2", seconds >= 8.5f, () -> play(client, ModSounds.CELESTIAL_WIND, origin, 0.65f * cfg.sfxVolume, 0.85f));
        once("cloud_p2", seconds >= 9.6f, () -> play(client, ModSounds.CLOUD_OPENING, origin, 0.75f * cfg.sfxVolume, 0.6f));

        // Phase 3: Infinite Expansion
        once("expand_p3_a", seconds >= 12.2f, () -> play(client, ModSounds.PAGODA_EXPAND, origin, 0.95f * cfg.sfxVolume, 0.65f));
        once("expand_p3_b", seconds >= 17.0f, () -> play(client, ModSounds.PAGODA_EXPAND, origin, 1.0f * cfg.sfxVolume, 0.52f));

        // Phase 4: Nine Celestial Gates (sequential bell for EVERY floor 1..9!)
        for (int fl = 1; fl <= 9; fl++) {
            float t = 22.2f + (fl - 1) * 0.72f;
            final int floor = fl;
            once("bell_fl_" + floor, seconds >= t, () -> {
                SoundEvent bell = floor <= 3 ? ModSounds.PAGODA_BELL_01
                    : (floor <= 6 ? ModSounds.PAGODA_BELL_02 : ModSounds.PAGODA_BELL_03);
                play(client, bell, origin, 0.95f * cfg.sfxVolume, 0.72f + floor * 0.055f);
            });
        }
        once("dragon_roar_a", seconds >= 23.8f, () -> play(client, ModSounds.DRAGON_ROAR, origin, 0.95f * cfg.sfxVolume, 0.85f));
        once("formation_p4", seconds >= 26.8f, () -> play(client, ModSounds.FORMATION_ACTIVATE, origin, 1.0f * cfg.sfxVolume, 0.95f));
        once("dragon_roar_b", seconds >= 28.5f, () -> play(client, ModSounds.DRAGON_ROAR, origin, 0.90f * cfg.sfxVolume, 0.72f));

        // Phase 5: Silence drop before Thai voice line & Absolute Seal impact
        once("silence_p5", seconds >= 30.2f, CinematicAudioDirector::stopMusic);
        once("voice_1", seconds >= 31.2f, () -> play(client, ModSounds.VOICE_SEAL_THAI, origin, 1.0f * cfg.voiceVolume, 0.95f));
        once("charge_p5", seconds >= 33.4f, () -> play(client, ModSounds.SEALING_CHARGE, origin, 0.95f * cfg.sfxVolume, 0.85f));
        once("chains_p5", seconds >= 35.1f, () -> play(client, ModSounds.SEALING_CHAINS, origin, 0.9f * cfg.sfxVolume, 0.88f));
        once("impact_p5", seconds >= 36.35f, () -> play(client, ModSounds.SEALING_IMPACT, origin, 1.0f * cfg.sfxVolume, 0.65f));

        // Phase 6: Return to Immortal
        once("return_p6", seconds >= 38.5f, () -> play(client, ModSounds.PAGODA_RETURN, origin, 0.9f * cfg.sfxVolume, 1.1f));
        once("final_bell", seconds >= 44.4f, () -> play(client, ModSounds.PAGODA_BELL_01, origin, 0.85f * cfg.sfxVolume, 0.78f));
    }

    private static void once(String key, boolean condition, Runnable action) {
        if (condition && FIRED.add(key)) {
            action.run();
        }
    }

    private static void play(MinecraftClient client, SoundEvent event, Vec3d pos, float volume, float pitch) {
        if (volume <= 0.01f) return;
        client.getSoundManager().play(new PositionedSoundInstance(
            event.getId(), SoundCategory.PLAYERS, volume, pitch,
            SoundInstance.createRandom(), false, 0,
            SoundInstance.AttenuationType.NONE, pos.x, pos.y, pos.z, true
        ));
    }
}
