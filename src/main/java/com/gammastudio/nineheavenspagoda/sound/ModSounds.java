package com.gammastudio.nineheavenspagoda.sound;

import com.gammastudio.nineheavenspagoda.NineHeavensPagodaMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
    public static final SoundEvent PAGODA_SUMMON = registerEvent("pagoda_summon");
    public static final SoundEvent PAGODA_FLOAT = registerEvent("pagoda_float");
    public static final SoundEvent PAGODA_EXPAND = registerEvent("pagoda_expand");
    public static final SoundEvent PAGODA_BELL_01 = registerEvent("pagoda_bell_01");
    public static final SoundEvent PAGODA_BELL_02 = registerEvent("pagoda_bell_02");
    public static final SoundEvent PAGODA_BELL_03 = registerEvent("pagoda_bell_03");
    public static final SoundEvent CELESTIAL_WIND = registerEvent("celestial_wind");
    public static final SoundEvent CLOUD_OPENING = registerEvent("cloud_opening");
    public static final SoundEvent DRAGON_ROAR = registerEvent("dragon_roar");
    public static final SoundEvent FORMATION_ACTIVATE = registerEvent("formation_activate");
    public static final SoundEvent SEALING_CHARGE = registerEvent("sealing_charge");
    public static final SoundEvent SEALING_IMPACT = registerEvent("sealing_impact");
    public static final SoundEvent SEALING_CHAINS = registerEvent("sealing_chains");
    public static final SoundEvent PAGODA_RETURN = registerEvent("pagoda_return");
    public static final SoundEvent ULTIMATE_MUSIC = registerEvent("ultimate_music");
    public static final SoundEvent VOICE_SEAL_THAI = registerEvent("voice_seal_thai");

    private ModSounds() {}

    private static SoundEvent registerEvent(String name) {
        Identifier id = NineHeavensPagodaMod.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void register() {
        // Static initializers perform registration
    }
}
