package com.oneanimeblock;

import java.util.List;

/** The values the game uses. {@link ModSettings} fills them from the config file. */
public record Settings(int legendsChance, int legendsMaxWait, int animeShare, int bossItems, boolean noRepeats,
                       int bonusChance, boolean waves, boolean bosses, int waveEvery, int maxEnemies,
                       boolean autoStart, List<String> extraModIds, List<String> neverDrop,
                       int matchMinutes, int matchBorderSeconds, int matchPrize) {
    public static final List<String> NEVER_DROP = List.of("spawn_egg", "creative", "debug", "dummy", "placeholder", "icon", "logo", "admin");
    public static final Settings DEFAULT = new Settings(5, 30, 85, 2, true, 35, true, true, 20, 16, true, List.of(), NEVER_DROP, 30, 240, 3);
}
