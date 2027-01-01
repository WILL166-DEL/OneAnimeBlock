package com.oneanimeblock;

import java.util.List;
import java.util.Map;

/** One chapter of the game. Loot is written as "item weight", "item weight amount" or "item weight min-max". */
public record Arc(String name, String color, int length, List<String> main, List<String> bonus,
                  Map<Integer, String> gifts, List<String> foes, String boss, String reward) {

    /** Foes are written as "mob|name|health|weapon|armour". Gifts starting with @ are animals. */
    public static final List<Arc> ALL = List.of(
        new Arc("Academy Arc", "#ff9ecb", 60,
            List.of("grass_block 8", "dirt 10", "cherry_log 12", "cherry_leaves 4", "oak_log 8", "cobblestone 14", "clay_ball 5 4", "coal 5 1-2", "bookshelf 2", "pumpkin 2", "melon_slice 3 3-6", "raw_copper 3 2-4", "raw_iron 3", "sand 4 1-2"),
            List.of("stick 6 2-4", "apple 5", "bread 5", "string 4 1-3", "bone_meal 5 2-4", "cherry_sapling 2", "oak_sapling 3", "iron_ingot 4 1-3", "bucket 1", "leather 3 1-3"),
            Map.of(4, "oak_sapling 1 3,bone_meal 1 8,dirt 1 8,bread 1 6,torch 1 8", 14, "@cow,@cow,@sheep,@sheep,@chicken,@chicken", 20, "water_bucket 1 1,water_bucket 1 1,lava_bucket 1 1", 38, "wheat_seeds 1 6,sugar_cane 1 3,carrot 1 2,potato 1 2,sand 1 8"),
            List.of("zombie|Rowdy Upperclassman|18|wooden_sword|", "skeleton|Archery Club Member|16|bow|"),
            "zombie|Kendo Club Captain|60|stone_sword|iron",
            "iron_ingot 1 8,shield 1 1,golden_apple 1 1"),
        new Arc("Spirit Forest Arc", "#b9a3ff", 90,
            List.of("moss_block 9", "dark_oak_log 9", "spruce_log 7", "mud 5", "mossy_cobblestone 6", "cobbled_deepslate 6", "raw_iron 8 1-2", "coal 5 1-3", "raw_gold 4", "lapis_lazuli 4 4-8", "amethyst_shard 4 2-4", "soul_soil 4", "jack_o_lantern 2", "bone_block 2", "cobweb 1"),
            List.of("bone 4 1-3", "glow_berries 4 1-3", "lantern 3", "gold_ingot 4 1-3", "experience_bottle 4 2-4", "ender_pearl 2", "honey_bottle 2", "golden_apple 1", "bamboo 3 2-4", "sweet_berries 3 2-4"),
            Map.of(8, "iron_ingot 1 6,lantern 1 4,dark_oak_sapling 1 4", 45, "@fox,@fox,@wolf,@pig,@pig"),
            List.of("stray|Lost Traveler|20|bow|", "zombie|Moss Shambler|26|stone_axe|leather"),
            "wither_skeleton|Lantern-Tailed Warden|110|iron_sword|chainmail",
            "diamond 1 3,golden_apple 1 2,enchanting_table 1 1"),
        new Arc("Mecha District Arc", "#5ff5ff", 120,
            List.of("light_gray_concrete 6", "cyan_concrete 4", "magenta_concrete 4", "cobbled_deepslate 6", "raw_iron 9 1-3", "redstone 7 4-5", "raw_gold 5 1-2", "raw_copper 5 2-5", "lapis_lazuli 4 4-9", "diamond 2", "quartz_block 4", "tinted_glass 3", "sea_lantern 3", "iron_block 1", "redstone_lamp 2"),
            List.of("redstone 5 3-8", "quartz 5 2-5", "glowstone_dust 4 2-4", "gunpowder 4 1-3", "ender_pearl 3 1-2", "firework_rocket 3 3-6", "piston 2 1-3", "observer 2 1-2", "hopper 2", "golden_carrot 4 1-3", "diamond 1"),
            Map.of(10, "iron_ingot 1 12,redstone 1 16,glass 1 16,golden_carrot 1 6", 75, "ender_pearl 1 3,copper_ingot 1 16,quartz 1 8"),
            List.of("skeleton|Patrol Unit|24|bow|chainmail", "zombie|Scrap Runner|24|iron_axe|"),
            "husk|Prototype Frame 00|180|diamond_sword|iron",
            "diamond 1 6,ender_pearl 1 4,totem_of_undying 1 1"),
        new Arc("Demon Realm Arc", "#ff4f5e", 150,
            List.of("netherrack 9", "blackstone 7", "gilded_blackstone 3", "crimson_stem 6", "warped_stem 4", "quartz 7 1-3", "gold_nugget 6 4-9", "soul_sand 4", "basalt 4", "magma_block 3", "glowstone 4", "shroomlight 2", "nether_bricks 4", "diamond 3", "raw_gold 3 1-3", "ancient_debris 1"),
            List.of("blaze_powder 4 1-2", "magma_cream 3 1-2", "nether_wart 4 1-3", "obsidian 3 1-3", "blaze_rod 4 1-2", "ender_pearl 4 1-3", "golden_apple 3", "diamond 2 1-2", "netherite_scrap 1", "experience_bottle 3 4-8"),
            Map.of(8, "obsidian 1 10,flint_and_steel 1 1,golden_helmet 1 1", 95, "golden_apple 1 2,nether_wart 1 4,blaze_rod 1 2,soul_sand 1 4"),
            List.of("wither_skeleton|Ashen Blade|34|stone_sword|", "blaze|Living Ember|20||"),
            "wither_skeleton|General of the Crimson Gate|260|netherite_sword|netherite",
            "netherite_scrap 1 4,netherite_upgrade_smithing_template 1 1,blaze_rod 1 6"),
        new Arc("Tournament Arc", "#ffc93c", 180,
            List.of("smooth_quartz 7", "gold_block 1", "red_terracotta 5", "white_concrete 5", "cherry_log 5", "end_stone 6", "purpur_block 3", "diamond 5 1-2", "emerald 4 1-2", "raw_gold 5 1-3", "raw_iron 6 1-3", "redstone 4 4-5", "lapis_lazuli 4 4-9", "ancient_debris 1", "hay_block 2", "sea_lantern 2"),
            List.of("emerald 4 1-3", "experience_bottle 4 2-5", "arrow 4 6-12", "golden_carrot 4 1-3", "ender_pearl 3 1-2", "chorus_fruit 3 1-4", "golden_apple 4", "netherite_scrap 1", "shulker_shell 1", "diamond 3 1-3"),
            Map.of(10, "arrow 1 32,golden_apple 1 2,cooked_beef 1 12", 150, "cooked_beef 1 16,golden_apple 1 3,totem_of_undying 1 1"),
            List.of("vindicator|Bracket Striker|36|iron_axe|", "pillager|Bracket Sharpshooter|32|crossbow|", "husk|Bracket Heavyweight|60||golden"),
            "husk|The Undefeated|400|netherite_axe|diamond",
            "end_portal_frame 1 12,ender_eye 1 12,netherite_ingot 1 2,enchanted_golden_apple 1 1")
    );
}
