package com.oneanimeblock;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiConsumer;

/** Connects the rules in {@link Game} to Forge. */
@Mod(OneAnimeBlock.ID)
public class OneAnimeBlock {
    public static final String ID = "one_anime_block";
    private static final Logger LOG = LogUtils.getLogger();
    private final Random random = new Random();
    private static LegendsItems found;
    private static Settings foundWith;
    private static ArenaWorld arena;
    private static Deathmatch match;

    public OneAnimeBlock() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ModSettings.SPEC);
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** The list is made once, and again after the config file changes. */
    private static synchronized LegendsItems legends(Settings settings) {
        if (found != null && settings.equals(foundWith)) {
            return found;
        }
        Map<String, String> mods = new HashMap<>();
        ModList.get().getMods().forEach(mod -> mods.put(mod.getModId(), mod.getDisplayName()));
        List<String> items = new ArrayList<>();
        ForgeRegistries.ITEMS.getKeys().forEach(id -> items.add(id.toString()));
        found = LegendsItems.find(mods, items, settings);
        foundWith = settings;
        LOG.info("Found {} anime items and {} core items from the Legends mods", found.anime().size(), found.core().size());
        return found;
    }

    private Game game(MinecraftServer server) {
        ProgressData data = ProgressData.get(server);
        data.setDirty();
        Settings settings = ModSettings.read();
        CommandSourceStack source = server.createCommandSourceStack().withSuppressedOutput();
        return new Game(data.progress, settings, legends(settings), command -> server.getCommands().performPrefixedCommand(source, command), random);
    }

    private static Progress progress(MinecraftServer server) {
        return ProgressData.get(server).progress;
    }

    // ------------------------------------------------------------ the deathmatch

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        arena = new ArenaWorld(server, amount -> game(server).prizes(amount));
        match = new Deathmatch(progress(server), arena);
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        arena = null;
        match = null;
    }

    public static Deathmatch match() {
        return match;
    }

    public static ArenaWorld arena() {
        return arena;
    }

    private static boolean inArena(Object level) {
        return level instanceof ServerLevel server && server.dimension() == ArenaWorld.DIMENSION;
    }

    /** Losing in the arena is not a real death: no death screen, and nothing is dropped or lost. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDefeat(LivingDeathEvent event) {
        if (match != null && event.getEntity() instanceof ServerPlayer player && match.takesPart(player.getStringUUID())) {
            event.setCanceled(true);
            Entity by = event.getSource().getEntity();
            match.defeated(player.getStringUUID(), by == null || by == player ? null : by.getName().getString());
        }
    }

    /** Nobody gets hurt before "FIGHT!" or after the end. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onHurt(LivingAttackEvent event) {
        if (match != null && event.getEntity() instanceof ServerPlayer player) {
            String id = player.getStringUUID();
            if (match.takesPart(id) && !match.fighting(id)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (match != null) {
            match.left(event.getEntity().getStringUUID());
        }
    }

    /** Somebody who left during a match, or whose game crashed, goes home when they come back. */
    @SubscribeEvent
    public void onReturn(PlayerEvent.PlayerLoggedInEvent event) {
        String id = event.getEntity().getStringUUID();
        if (arena != null && event.getEntity() instanceof ServerPlayer player && ProgressData.get(player.getServer()).homes.containsKey(id)) {
            arena.home(id);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onArenaBreak(BlockEvent.BreakEvent event) {
        if (inArena(event.getLevel()) && !event.getPlayer().isCreative()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onArenaPlace(BlockEvent.EntityPlaceEvent event) {
        if (inArena(event.getLevel()) && !(event.getEntity() instanceof Player player && player.isCreative())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onArenaExplosion(ExplosionEvent.Detonate event) {
        if (inArena(event.getLevel())) {
            event.getAffectedBlocks().clear();
        }
    }

    // ------------------------------------------------------------ the One Block

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Progress p = progress(level.getServer());
        BlockPos pos = event.getPos();
        if (!p.on || pos.getX() != p.x || pos.getY() != p.y || pos.getZ() != p.z || !level.dimension().location().toString().equals(p.dimension)) {
            return;
        }
        // The block is never really removed, so nobody falls and it never changes
        event.setCanceled(true);
        game(level.getServer()).broken();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = event.getServer();
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (match != null) {
            match.tick();
        }
        if (server.getTickCount() % 20 == 0) {
            if (match != null) {
                match.second(ModSettings.read());
                ProgressData.get(server).setDirty();
            }
            if (progress(server).on) {
                game(server).repair();
            }
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        MinecraftServer server = event.getEntity().getServer();
        if (server != null && event.getEntity().getTags().contains("oab_boss") && progress(server).on) {
            game(server).bossDefeated();
        }
    }

    @SubscribeEvent
    public void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.getServer();
        ServerLevel level = player.serverLevel();
        if (progress(server).on || !ModSettings.read().autoStart() || level.dimension() != Level.OVERWORLD
            || !level.getBiome(new BlockPos(0, 64, 0)).is(Biomes.THE_VOID)) {
            return;
        }
        game(server).start("minecraft:overworld", 0, 64, 0);
        CommandSourceStack source = server.createCommandSourceStack().withSuppressedOutput();
        for (String command : List.of("gamerule spawnRadius 0", "setworldspawn 0 65 0", "tp @a 0.5 65 0.5")) {
            server.getCommands().performPrefixedCommand(source, command);
        }
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("oneblock").requires(source -> source.hasPermission(2))
            .then(command("start", false, (source, game) -> {
                BlockPos feet = BlockPos.containing(source.getPosition());
                game.start(source.getLevel().dimension().location().toString(), feet.getX(), feet.getY() - 1, feet.getZ());
            }))
            .then(command("status", false, (source, game) -> {
                LegendsItems items = legends(ModSettings.read());
                game.say(progress(source.getServer()).on ? game.status() : "Not started. Stand where you want the block and type /oneblock start", "white");
                game.say("Legends items found: " + items.anime().size() + " anime, " + items.core().size() + " core", items.anime().isEmpty() ? "red" : "green");
            }))
            .then(command("legends", true, (source, game) -> game.dropLegends(1, "Test drop: one Legends item.")))
            .then(command("wave", true, (source, game) -> game.wave()))
            .then(command("nextarc", true, (source, game) -> game.nextArc()))
            .then(Commands.literal("deathmatch")
                .then(command("start", false, (source, game) -> {
                    if (!match.start()) {
                        game.say("A deathmatch is already running.", "red");
                    }
                }))
                .then(command("stop", false, (source, game) -> {
                    match.stop(ModSettings.read());
                    game.say("The clock for the next deathmatch starts again.", "green");
                })))
            .then(command("list", false, (source, game) -> {
                LegendsItems items = legends(ModSettings.read());
                LOG.info("Anime items: {}", items.anime());
                LOG.info("Core items: {}", items.core());
                game.say("The full item list is in logs/latest.log", "green");
            })));
    }

    private LiteralArgumentBuilder<CommandSourceStack> command(String name, boolean needsGame, BiConsumer<CommandSourceStack, Game> action) {
        return Commands.literal(name).executes(context -> {
            MinecraftServer server = context.getSource().getServer();
            Game game = game(server);
            if (needsGame && !progress(server).on) {
                game.say("Not started. Stand where you want the block and type /oneblock start", "red");
                return 0;
            }
            action.accept(context.getSource(), game);
            return 1;
        });
    }
}
