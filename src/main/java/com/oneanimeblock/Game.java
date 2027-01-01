package com.oneanimeblock;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The rules of One Anime Block. It talks to Minecraft only through commands. */
public class Game {
    /** Runs one command as the server and returns its result. */
    public interface Commands {
        int run(String command);
    }

    private record Step(int radius, String block) {
    }

    private record Loot(String item, int weight, int min, int max) {
        static Loot of(String text) {
            String[] p = text.split(" ");
            String[] n = (p.length > 2 ? p[2] : "1").split("-");
            return new Loot(p[0], Integer.parseInt(p[1]), Integer.parseInt(n[0]), Integer.parseInt(n[n.length - 1]));
        }
    }

    /** Total breaks -> how far the island reaches. */
    private static final Map<Integer, Step> ISLAND = Map.of(
        3, new Step(1, "cherry_planks"), 20, new Step(2, "grass_block"), 45, new Step(3, "grass_block"),
        140, new Step(4, "grass_block"), 260, new Step(5, "grass_block"), 400, new Step(6, "grass_block"));

    private final Progress p;
    private final Settings settings;
    private final LegendsItems legends;
    private final Commands commands;
    private final Random random;

    public Game(Progress progress, Settings settings, LegendsItems legends, Commands commands, Random random) {
        this.p = progress;
        this.settings = settings;
        this.legends = legends;
        this.commands = commands;
        this.random = random;
    }

    // ------------------------------------------------------------ what players do

    public void start(String dimension, int x, int y, int z) {
        p.begin(dimension, x, y, z);
        run("setblock ~ ~ ~ minecraft:grass_block");
        announceArc();
        say("Break the grass block under you. It always comes back!", "green");
    }

    /** Called for every break of the One Block. The block itself is never removed. */
    public void broken() {
        Arc arc = arc();
        p.total++;
        p.count++;
        p.wait++;
        drop(pick(arc.main()));
        if (chance(settings.bonusChance())) {
            drop(pick(arc.bonus()));
        }
        if (p.total == 10 || chance(settings.legendsChance()) || p.wait >= settings.legendsMaxWait()) {
            p.wait = 0;
            dropLegends(1, "The One Block dropped a Legends item!");
        }
        Step step = ISLAND.get(p.total);
        if (step != null) {
            grow(step);
        }
        String gift = arc.gifts().get(p.count);
        if (gift != null) {
            gift(gift);
        }
        if (settings.waves() && p.total > 25 && p.total % settings.waveEvery() == 0 && p.count < arc.length() && enemies() < settings.maxEnemies()) {
            wave();
        }
        JsonArray bar = new JsonArray();
        bar.add(text(arc.name() + "  ", arc.color()));
        bar.add(text(Math.min(p.count, arc.length()) + " / " + arc.length(), "white"));
        commands.run("title @a actionbar " + bar);
        if (p.count >= arc.length()) {
            nextArc();
        }
    }

    public void bossDefeated() {
        dropLegends(settings.bossItems(), "Boss defeated! It left Legends items at the One Block.");
    }

    /** Puts the grass back if an explosion, a shovel or a covering block changed it. */
    public void repair() {
        commands.run("execute in " + p.dimension + " if loaded " + p.at() + " unless block " + p.at()
            + " minecraft:grass_block run setblock " + p.at() + " minecraft:grass_block");
    }

    public void nextArc() {
        Arc done = arc();
        say(done.name() + " cleared!", "gold");
        for (String item : done.reward().split(",")) {
            drop(Loot.of(item));
        }
        if (settings.bosses()) {
            say("Boss: " + done.boss().split("\\|")[1] + "! Defeat it to win Legends items.", "red");
            foe(done.boss(), true, done.color());
            run("playsound minecraft:event.raid.horn master @a ~ ~ ~ 2 1");
        }
        p.arc++;
        p.count = 0;
        announceArc();
    }

    public void wave() {
        Arc arc = arc();
        say("Enemies from the " + arc.name() + " are here!", "red");
        int amount = between(2, 3 + Math.min(2, p.arc));
        for (int i = 0; i < amount; i++) {
            foe(arc.foes().get(random.nextInt(arc.foes().size())), false, arc.color());
        }
    }

    public void dropLegends(int amount, String message) {
        for (int i = 0; i < amount; i++) {
            String item = legendsItem();
            if (item == null) {
                if (!p.warned) {
                    p.warned = true;
                    say("No Legends items found. Check that Legends Mod: Core and Legends: Anime are in the mods folder.", "red");
                }
                return;
            }
            drop(new Loot(item, 1, 1, 1));
        }
        run("particle minecraft:end_rod ~0.5 ~1.4 ~0.5 0.3 0.4 0.3 0.05 40");
        run("playsound minecraft:block.amethyst_block.chime master @a ~ ~1 ~ 1 1.2");
        say(message, "light_purple");
    }

    /** Random Legends items for the winner of a deathmatch. Empty when no Legends mod is installed. */
    public List<String> prizes(int amount) {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < amount; i++) {
            String item = legendsItem();
            if (item != null) {
                items.add(item);
            }
        }
        return items;
    }

    public String status() {
        return arc().name() + ", " + p.count + " / " + arc().length() + ". Total breaks: " + p.total + ". Block at " + p.at();
    }

    // ------------------------------------------------------------ parts

    private Arc arc() {
        return Arc.ALL.get(p.arc % Arc.ALL.size());
    }

    private String legendsItem() {
        boolean anime = !legends.anime().isEmpty() && (legends.core().isEmpty() || chance(settings.animeShare()));
        List<String> all = anime ? legends.anime() : legends.core();
        if (all.isEmpty()) {
            return null;
        }
        if (!settings.noRepeats()) {
            return all.get(random.nextInt(all.size()));
        }
        Set<String> seen = anime ? p.seenAnime : p.seenCore;
        List<String> fresh = all.stream().filter(i -> !seen.contains(i)).toList();
        if (fresh.isEmpty()) {
            seen.clear();
            fresh = all;
        }
        String item = fresh.get(random.nextInt(fresh.size()));
        seen.add(item);
        return item;
    }

    private void grow(Step step) {
        int r = step.radius();
        p.radius = r;
        run("fill ~-" + r + " ~ ~-" + r + " ~" + r + " ~ ~" + r + " minecraft:" + step.block() + " keep");
        say("The island grows!", "green");
    }

    private void gift(String list) {
        say("A gift arrives!", "aqua");
        for (String gift : list.split(",")) {
            if (gift.startsWith("@")) {
                run("summon minecraft:" + gift.substring(1) + " ~0.5 ~1 ~0.5");
            } else {
                drop(Loot.of(gift));
            }
        }
    }

    private int enemies() {
        return commands.run("execute in " + p.dimension + " positioned " + p.at() + " if entity @e[tag=oab_foe,distance=..48]");
    }

    private void foe(String line, boolean boss, String color) {
        String[] f = line.split("\\|", -1);
        int r = Math.max(1, p.radius);
        List<String> nbt = new ArrayList<>();
        nbt.add("Tags:[\"oab_foe\"" + (boss ? ",\"oab_boss\"" : "") + "]");
        nbt.add("CustomName:'" + text(f[1], color) + "'");
        nbt.add("PersistenceRequired:1b");
        nbt.add("Health:" + f[2] + "f");
        nbt.add("Attributes:[{Name:\"minecraft:generic.max_health\",Base:" + f[2] + "d}"
            + (boss ? ",{Name:\"minecraft:generic.knockback_resistance\",Base:0.7d},{Name:\"minecraft:generic.follow_range\",Base:48d}" : "") + "]");
        nbt.add("HandItems:[" + (f[3].isEmpty() ? "{}" : one(f[3])) + ",{}]");
        nbt.add("HandDropChances:[0f,0f]");
        nbt.add("ArmorItems:[" + Stream.of("boots", "leggings", "chestplate", "helmet")
            .map(piece -> f[4].isEmpty() ? "{}" : one(f[4] + "_" + piece)).collect(Collectors.joining(",")) + "]");
        nbt.add("ArmorDropChances:[0f,0f,0f,0f]");
        if (boss) {
            nbt.add("CustomNameVisible:1b");
        }
        if (f[0].equals("zombie") || f[0].equals("husk")) {
            nbt.add("IsBaby:0b");
        }
        run("summon minecraft:" + f[0] + " ~" + (between(-r, r) + 0.5) + " ~1 ~" + (between(-r, r) + 0.5) + " {" + String.join(",", nbt) + "}");
    }

    private static String one(String item) {
        return "{id:\"minecraft:" + item + "\",Count:1b}";
    }

    private void drop(Loot loot) {
        String id = loot.item().indexOf(':') < 0 ? "minecraft:" + loot.item() : loot.item();
        int stack = id.matches(".*(bucket|totem|shield|helmet|flint_and_steel).*") ? 1 : id.matches(".*(ender_pearl|honey_bottle).*") ? 16 : 64;
        for (int left = between(loot.min(), loot.max()); left > 0; left -= stack) {
            run("summon minecraft:item ~0.5 ~1.2 ~0.5 {Item:{id:\"" + id + "\",Count:" + Math.min(left, stack) + "b},PickupDelay:5s,Motion:[0.0d,0.15d,0.0d]}");
        }
    }

    private Loot pick(List<String> table) {
        List<Loot> loot = table.stream().map(Loot::of).toList();
        int roll = random.nextInt(loot.stream().mapToInt(Loot::weight).sum());
        for (Loot l : loot) {
            roll -= l.weight();
            if (roll < 0) {
                return l;
            }
        }
        return loot.get(0);
    }

    private boolean chance(int percent) {
        return random.nextInt(100) < percent;
    }

    private int between(int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    private void announceArc() {
        commands.run("title @a subtitle " + text("Season " + (p.arc / Arc.ALL.size() + 1), "gray"));
        JsonObject title = text(arc().name(), arc().color());
        title.addProperty("bold", true);
        commands.run("title @a title " + title);
    }

    public void say(String message, String color) {
        JsonArray line = new JsonArray();
        line.add(text("\u2726 ", "light_purple"));
        line.add(text(message, color));
        commands.run("tellraw @a " + line);
    }

    private static JsonObject text(String text, String color) {
        JsonObject o = new JsonObject();
        o.addProperty("text", text);
        o.addProperty("color", color);
        return o;
    }

    /** Runs a command at the One Block. */
    private void run(String command) {
        commands.run("execute in " + p.dimension + " positioned " + p.at() + " run " + command);
    }
}
