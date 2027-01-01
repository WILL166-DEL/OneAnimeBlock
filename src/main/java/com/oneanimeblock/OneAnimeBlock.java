package com.oneanimeblock;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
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
        if (event.phase == TickEvent.Phase.END && server.getTickCount() % 20 == 0 && progress(server).on) {
            game(server).repair();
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
