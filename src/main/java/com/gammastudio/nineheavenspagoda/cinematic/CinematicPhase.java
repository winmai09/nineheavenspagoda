package com.gammastudio.nineheavenspagoda.cinematic;

public enum CinematicPhase {
    AWAKENING(1, 0, 99, "The Awakening"),
    COMMAND_OF_HEAVEN(2, 100, 239, "Command of Heaven"),
    INFINITE_EXPANSION(3, 240, 439, "The Infinite Expansion"),
    NINE_CELESTIAL_GATES(4, 440, 599, "Nine Celestial Gates"),
    ABSOLUTE_SEAL(5, 600, 759, "Absolute Seal"),
    RETURN_TO_IMMORTAL(6, 760, 899, "Return to the Immortal");

    public static final int TOTAL_TICKS = 900; // Exactly 45.0 seconds at 20 TPS
    public static final float TOTAL_SECONDS = 45.0f;
    public static final int SEAL_IMPACT_TICK = 728; // Synchronized with final word "ผนึก!" (~36.4s)

    public final int index;
    public final int startTick;
    public final int endTick;
    public final String title;

    CinematicPhase(int index, int startTick, int endTick, String title) {
        this.index = index;
        this.startTick = startTick;
        this.endTick = endTick;
        this.title = title;
    }

    public static CinematicPhase fromTick(int tick) {
        if (tick < 100) return AWAKENING;
        if (tick < 240) return COMMAND_OF_HEAVEN;
        if (tick < 440) return INFINITE_EXPANSION;
        if (tick < 600) return NINE_CELESTIAL_GATES;
        if (tick < 760) return ABSOLUTE_SEAL;
        return RETURN_TO_IMMORTAL;
    }

    public static CinematicPhase fromIndex(int idx) {
        for (CinematicPhase p : values()) {
            if (p.index == idx) return p;
        }
        return AWAKENING;
    }
}
