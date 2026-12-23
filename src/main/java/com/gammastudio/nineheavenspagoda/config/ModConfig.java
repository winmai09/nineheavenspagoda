package com.gammastudio.nineheavenspagoda.config;

import com.gammastudio.nineheavenspagoda.NineHeavensPagodaMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
        .getConfigDir().resolve(NineHeavensPagodaMod.MOD_ID + ".json");

    private static volatile ModConfig INSTANCE = new ModConfig();

    public enum GraphicsPreset {
        LOW(500, 0, 2, false),
        MEDIUM(1500, 1, 1, false),
        HIGH(4000, 2, 0, true),
        ULTRA(8000, 2, 0, true);

        public final int maxCustomParticles;
        public final int dragonDetailLevel; // 0=minimal, 1=simplified, 2=full
        public final int forcedMinLod;      // 2=LOW, 1=MED, 0=HIGH/ULTRA
        public final boolean enhancedAtmosphere;

        GraphicsPreset(int maxCustomParticles, int dragonDetailLevel, int forcedMinLod, boolean enhancedAtmosphere) {
            this.maxCustomParticles = maxCustomParticles;
            this.dragonDetailLevel = dragonDetailLevel;
            this.forcedMinLod = forcedMinLod;
            this.enhancedAtmosphere = enhancedAtmosphere;
        }
    }

    // Visual & Camera Settings
    public GraphicsPreset graphicsPreset = GraphicsPreset.HIGH;
    public float cameraShakeIntensity = 1.0f;
    public float cinematicFov = 68.0f;
    public float effectBrightness = 1.0f;
    public float particleDensity = 1.0f;
    public int dragonDetail = 2;
    public boolean reducedFlashMode = false;
    public boolean disableForcedCamera = false;
    public boolean allowSkipCinematic = true;
    public boolean showThaiSubtitles = true;

    // Audio Settings
    public float musicVolume = 0.85f;
    public float voiceVolume = 1.0f;
    public float sfxVolume = 0.90f;

    // Gameplay & Server Settings
    public int ultimateCooldownSeconds = 180;
    public boolean creativeUltimateCooldown = false;
    public float ultimateDamage = 100000.0f;
    public float bossDamageLimit = 5000.0f;
    public float bossDamageMultiplier = 1.0f;
    public boolean damagePassiveAnimals = false;
    public int maxSimultaneousUltimates = 2;
    public boolean enableAlternativeRecipe = false;
    public List<String> protectedEntityIds = new ArrayList<>(List.of(
        "minecraft:armor_stand",
        "minecraft:villager",
        "minecraft:wandering_trader",
        "minecraft:iron_golem",
        "minecraft:allay"
    ));

    public static ModConfig get() {
        return INSTANCE;
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    INSTANCE = loaded;
                    return;
                }
            } catch (Exception e) {
                NineHeavensPagodaMod.LOGGER.error("Failed to read config, using defaults", e);
            }
        }
        INSTANCE = new ModConfig();
        save();
    }

    public static void reload() {
        load();
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (IOException e) {
            NineHeavensPagodaMod.LOGGER.error("Failed to save config", e);
        }
    }

    public void applyPreset(GraphicsPreset preset) {
        this.graphicsPreset = preset;
        this.dragonDetail = preset.dragonDetailLevel;
        this.particleDensity = switch (preset) {
            case LOW -> 0.45f;
            case MEDIUM -> 0.75f;
            case HIGH -> 1.0f;
            case ULTRA -> 1.25f;
        };
        save();
    }

    public int effectiveMaxParticles() {
        int base = graphicsPreset != null ? graphicsPreset.maxCustomParticles : 4000;
        return Math.max(100, Math.round(base * Math.max(0.1f, Math.min(2.0f, particleDensity))));
    }

    private void sanitize() {
        if (graphicsPreset == null) graphicsPreset = GraphicsPreset.HIGH;
        cameraShakeIntensity = clamp(cameraShakeIntensity, 0.0f, 2.0f);
        cinematicFov = clamp(cinematicFov, 45.0f, 110.0f);
        effectBrightness = clamp(effectBrightness, 0.2f, 1.5f);
        particleDensity = clamp(particleDensity, 0.1f, 2.0f);
        dragonDetail = Math.max(0, Math.min(2, dragonDetail));
        musicVolume = clamp(musicVolume, 0.0f, 1.0f);
        voiceVolume = clamp(voiceVolume, 0.0f, 1.0f);
        sfxVolume = clamp(sfxVolume, 0.0f, 1.0f);
        ultimateCooldownSeconds = Math.max(0, ultimateCooldownSeconds);
        ultimateDamage = Math.max(1.0f, ultimateDamage);
        bossDamageLimit = Math.max(0.0f, bossDamageLimit);
        bossDamageMultiplier = Math.max(0.0f, bossDamageMultiplier);
        maxSimultaneousUltimates = Math.max(1, Math.min(8, maxSimultaneousUltimates));
        if (protectedEntityIds == null) protectedEntityIds = new ArrayList<>();
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
