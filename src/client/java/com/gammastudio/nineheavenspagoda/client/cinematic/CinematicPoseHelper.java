package com.gammastudio.nineheavenspagoda.client.cinematic;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active caster animation timestamps so BipedEntityModelMixin animates
 * the player's actual skin, sleeves, armor, and cosmetic accessories smoothly
 * without ever replacing the player model.
 */
public final class CinematicPoseHelper {
    private static final Map<UUID, Float> ACTIVE_SECONDS = new ConcurrentHashMap<>();

    private CinematicPoseHelper() {}

    public static void update(UUID playerUuid, float seconds) {
        ACTIVE_SECONDS.put(playerUuid, seconds);
    }

    public static void remove(UUID playerUuid) {
        ACTIVE_SECONDS.remove(playerUuid);
    }

    public static void clearAll() {
        ACTIVE_SECONDS.clear();
    }

    public static boolean isCasting(UUID playerUuid) {
        return ACTIVE_SECONDS.containsKey(playerUuid);
    }

    public static float getElapsedSeconds(UUID playerUuid) {
        return ACTIVE_SECONDS.getOrDefault(playerUuid, 0.0f);
    }
}
