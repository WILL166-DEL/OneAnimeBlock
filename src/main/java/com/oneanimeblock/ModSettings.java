package com.oneanimeblock;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/** The config file: config/one_anime_block-common.toml */
public final class ModSettings {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue LEGENDS_CHANCE, LEGENDS_MAX_WAIT, ANIME_SHARE, BOSS_ITEMS, BONUS_CHANCE, WAVE_EVERY, MAX_ENEMIES, MATCH_MINUTES, MATCH_BORDER, MATCH_PRIZE;
    private static final ForgeConfigSpec.BooleanValue NO_REPEATS, WAVES, BOSSES, AUTO_START;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> EXTRA_MOD_IDS, NEVER_DROP;

    static {
        Settings d = Settings.DEFAULT;
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("legends_items");
        LEGENDS_CHANCE = b.comment("Chance of a Legends item per break, in percent").defineInRange("chance", d.legendsChance(), 0, 100);
        LEGENDS_MAX_WAIT = b.comment("The most breaks without a Legends item").defineInRange("max_wait", d.legendsMaxWait(), 1, 100000);
        ANIME_SHARE = b.comment("Out of 100 Legends drops, how many come from the anime pack. The rest come from the core mod").defineInRange("anime_share", d.animeShare(), 0, 100);
        NO_REPEATS = b.comment("Every item drops once before anything repeats").define("no_repeats", d.noRepeats());
        BOSS_ITEMS = b.comment("Legends items a boss gives").defineInRange("boss_items", d.bossItems(), 0, 64);
        EXTRA_MOD_IDS = b.comment("Other mods whose items may drop too, by mod id").defineListAllowEmpty(List.of("extra_mod_ids"), d::extraModIds, o -> o instanceof String);
        NEVER_DROP = b.comment("Items whose id contains one of these words never drop").defineListAllowEmpty(List.of("never_drop"), d::neverDrop, o -> o instanceof String);
        b.pop();
        b.push("game");
        BONUS_CHANCE = b.comment("Chance of a bonus drop per break, in percent").defineInRange("bonus_chance", d.bonusChance(), 0, 100);
        WAVES = b.comment("Groups of enemies").define("waves", d.waves());
        WAVE_EVERY = b.comment("Breaks between groups of enemies").defineInRange("wave_every", d.waveEvery(), 1, 100000);
        MAX_ENEMIES = b.comment("No new group while this many enemies are near the block").defineInRange("max_enemies", d.maxEnemies(), 1, 200);
        BOSSES = b.comment("A boss at the end of each arc").define("bosses", d.bosses());
        AUTO_START = b.comment("Start by itself in a new One Anime Block or The Void world").define("auto_start", d.autoStart());
        b.pop();
        b.push("deathmatch");
        MATCH_MINUTES = b.comment("Minutes of play between deathmatches. 0 turns them off, and /oneblock deathmatch start still works").defineInRange("minutes", d.matchMinutes(), 0, 100000);
        MATCH_BORDER = b.comment("Seconds the border needs to close").defineInRange("border_seconds", d.matchBorderSeconds(), 10, 3600);
        MATCH_PRIZE = b.comment("Legends items the winner gets").defineInRange("prize_items", d.matchPrize(), 0, 36);
        b.pop();
        SPEC = b.build();
    }

    private ModSettings() {
    }

    public static Settings read() {
        return new Settings(LEGENDS_CHANCE.get(), LEGENDS_MAX_WAIT.get(), ANIME_SHARE.get(), BOSS_ITEMS.get(), NO_REPEATS.get(),
            BONUS_CHANCE.get(), WAVES.get(), BOSSES.get(), WAVE_EVERY.get(), MAX_ENEMIES.get(), AUTO_START.get(),
            List.copyOf(EXTRA_MOD_IDS.get()), List.copyOf(NEVER_DROP.get()),
            MATCH_MINUTES.get(), MATCH_BORDER.get(), MATCH_PRIZE.get());
    }
}
