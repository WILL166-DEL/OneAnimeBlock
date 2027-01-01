package com.oneanimeblock;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.zip.GZIPInputStream;

/** The Celestial Colosseum: draws it, and moves players in and out of it. */
public class ArenaWorld implements Deathmatch.Arena {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(OneAnimeBlock.ID, "arena"));
    /** Players stand at this height. The floor is one block lower. */
    public static final int STAND = -60;
    private static final Logger LOG = LogUtils.getLogger();
    private static final int LOW = -64, EDGE = -64, FIRST = 2, RING = 33;

    /** The design: a list of blocks, and one number per place. It is read from the jar once. */
    private record Design(int sizeX, int sizeY, int sizeZ, BlockState[] blocks, byte[] places) {
        BlockState at(int x, int y, int z) {
            return blocks[places[(x * sizeY + y) * sizeZ + z] & 255];
        }

        static Design read() {
            try (InputStream file = ArenaWorld.class.getResourceAsStream("/one_anime_block_arena.bin.gz");
                 DataInputStream in = new DataInputStream(new GZIPInputStream(file))) {
                int x = in.readInt(), y = in.readInt(), z = in.readInt();
                BlockState[] blocks = new BlockState[in.readInt()];
                for (int i = 0; i < blocks.length; i++) {
                    blocks[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), in.readUTF(), false).blockState();
                }
                byte[] places = new byte[x * y * z];
                in.readFully(places);
                return new Design(x, y, z, blocks, places);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            } catch (CommandSyntaxException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static Design design;
    private final MinecraftServer server;
    private final ProgressData data;
    private final IntFunction<List<String>> prizes;
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private Boolean pvpBefore;
    private int column, changed;

    /** @param prizes gives the ids of that many random Legends items */
    public ArenaWorld(MinecraftServer server, IntFunction<List<String>> prizes) {
        this.server = server;
        this.data = ProgressData.get(server);
        this.prizes = prizes;
        bar.setVisible(false);
    }

    /** Null when the world was opened without the arena dimension. */
    public ServerLevel level() {
        return server.getLevel(DIMENSION);
    }

    // ------------------------------------------------------------ the building

    @Override
    public void startDrawing() {
        if (design == null) {
            design = Design.read();
        }
        column = changed = 0;
        ServerLevel level = level();
        if (level == null) {
            say("The arena is missing. Close and reopen the world (or restart the server) once.", "red");
        } else if (!drawnBefore(level)) {
            say("Building the Celestial Colosseum...", "light_purple");
        }
    }

    private static boolean drawnBefore(ServerLevel level) {
        return !level.getBlockState(new BlockPos(0, STAND - 1, 0)).is(Blocks.POLISHED_BLACKSTONE);
    }

    /** One chunk at a time. Only blocks that differ from the design are changed. */
    @Override
    public boolean drawNext() {
        ServerLevel level = level();
        if (level == null) {
            return false;
        }
        int across = (design.sizeX() + 15) / 16;
        int startX = column / across * 16, startZ = column % across * 16;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = startX; x < Math.min(startX + 16, design.sizeX()); x++) {
            for (int z = startZ; z < Math.min(startZ + 16, design.sizeZ()); z++) {
                for (int y = FIRST; y < design.sizeY(); y++) {
                    BlockState want = design.at(x, y, z);
                    if (want.isAir() && y + LOW < STAND) {
                        continue; // the ground below the floor stays as it is
                    }
                    pos.set(x + EDGE, y + LOW, z + EDGE);
                    if (level.getBlockState(pos) != want) {
                        level.setBlock(pos, want, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                        changed++;
                    }
                }
            }
        }
        if (++column < across * across) {
            return false;
        }
        LOG.info("The arena is ready, {} blocks were placed", changed);
        return true;
    }

    /** How many places differ from the design. Used by the tests. */
    public int differences() {
        int wrong = 0;
        for (int x = 0; x < design.sizeX(); x++) {
            for (int z = 0; z < design.sizeZ(); z++) {
                for (int y = FIRST; y < design.sizeY(); y++) {
                    BlockState want = design.at(x, y, z);
                    if ((!want.isAir() || y + LOW >= STAND) && level().getBlockState(new BlockPos(x + EDGE, y + LOW, z + EDGE)) != want) {
                        if (wrong++ < 20) {
                            LOG.info("Differs at {} {} {}: {} instead of {}", x + EDGE, y + LOW, z + EDGE, level().getBlockState(new BlockPos(x + EDGE, y + LOW, z + EDGE)), want);
                        }
                    }
                }
            }
        }
        return wrong;
    }

    @Override
    public void clean() {
        List<Entity> old = new ArrayList<>();
        level().getAllEntities().forEach(e -> {
            if (e instanceof ItemEntity || e instanceof ExperienceOrb || e instanceof Projectile) {
                old.add(e);
            }
        });
        old.forEach(Entity::discard);
    }

    // ------------------------------------------------------------ players

    private ServerPlayer player(String id) {
        return server.getPlayerList().getPlayer(UUID.fromString(id));
    }

    private List<ServerPlayer> everybody() {
        return server.getPlayerList().getPlayers();
    }

    @Override
    public List<String> fighters() {
        return everybody().stream().filter(p -> !p.isSpectator() && p.isAlive()).map(Entity::getStringUUID).toList();
    }

    @Override
    public boolean online(String id) {
        return player(id) != null;
    }

    @Override
    public boolean inside(String id) {
        return player(id).level().dimension() == DIMENSION;
    }

    @Override
    public String name(String id) {
        ServerPlayer player = player(id);
        return player == null ? "A fighter" : player.getGameProfile().getName();
    }

    @Override
    public void enter(String id, double degrees) {
        ServerPlayer player = player(id);
        CompoundTag home = new CompoundTag();
        home.putString("dimension", player.level().dimension().location().toString());
        home.putDouble("x", player.getX());
        home.putDouble("y", player.getY());
        home.putDouble("z", player.getZ());
        home.putFloat("yaw", player.getYRot());
        home.putFloat("pitch", player.getXRot());
        home.putInt("mode", player.gameMode.getGameModeForPlayer().getId());
        data.homes.put(id, home);
        data.setDirty();
        double turn = Math.toRadians(degrees);
        move(player, level(), -Math.sin(turn) * RING, STAND, Math.cos(turn) * RING, (float) degrees + 180, 0);
        player.setGameMode(GameType.ADVENTURE);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().eat(20, 1);
        player.clearFire();
        showBorder(player);
    }

    @Override
    public void watch(String id) {
        ServerPlayer player = player(id);
        if (player == null) {
            return;
        }
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        player.setGameMode(GameType.SPECTATOR);
        move(player, level(), 0.5, -46, 20.5, 180, 30);
        showBorder(player);
        player.connection.send(new ClientboundSetSubtitleTextPacket(text("You go home with all your items when the match ends", "gray")));
        player.connection.send(new ClientboundSetTitleTextPacket(text("You are out", "gray")));
    }

    @Override
    public void home(String id) {
        ServerPlayer player = player(id);
        CompoundTag home = data.homes.remove(id);
        data.setDirty();
        if (player == null || home == null) {
            return;
        }
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(home.getString("dimension"))));
        player.setGameMode(GameType.byId(home.getInt("mode")));
        if (level == null) {
            BlockPos spawn = server.overworld().getSharedSpawnPos();
            move(player, server.overworld(), spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, 0, 0);
        } else {
            move(player, level, home.getDouble("x"), home.getDouble("y"), home.getDouble("z"), home.getFloat("yaw"), home.getFloat("pitch"));
        }
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4, false, false));
    }

    private static void move(ServerPlayer player, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
        player.stopRiding();
        player.teleportTo(level, x, y, z, yaw, pitch);
        player.resetFallDistance();
    }

    @Override
    public void prize(String id) {
        ServerPlayer player = player(id);
        List<String> items = prizes.apply(ModSettings.read().matchPrize());
        if (items.isEmpty()) {
            player.getInventory().placeItemBackInInventory(new ItemStack(Items.DIAMOND, 5));
        }
        for (String item : items) {
            player.getInventory().placeItemBackInInventory(new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(item))));
        }
        player.sendSystemMessage(text("Your prize is in your inventory.", "light_purple"));
    }

    @Override
    public void hurt(String id, int percent) {
        ServerPlayer player = player(id);
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().fellOutOfWorld(), player.getMaxHealth() * percent / 100f);
    }

    @Override
    public void allowPvp(boolean allow) {
        if (allow) {
            if (pvpBefore == null) {
                pvpBefore = server.isPvpAllowed();
            }
            server.setPvpAllowed(true);
        } else if (pvpBefore != null) {
            server.setPvpAllowed(pvpBefore);
            pvpBefore = null;
        }
    }

    // ------------------------------------------------------------ the border, only in the arena

    @Override
    public void border(double size, int seconds) {
        WorldBorder border = level().getWorldBorder();
        border.setCenter(0, 0);
        border.setDamageSafeZone(0);
        border.setDamagePerBlock(1);
        border.setWarningBlocks(6);
        if (seconds > 0) {
            border.lerpSizeBetween(border.getSize(), size, seconds * 1000L);
        } else {
            border.setSize(size);
        }
        level().players().forEach(this::showBorder);
    }

    private void showBorder(ServerPlayer player) {
        player.connection.send(new ClientboundInitializeBorderPacket(level().getWorldBorder()));
    }

    // ------------------------------------------------------------ messages

    private static MutableComponent text(String text, String color) {
        return Component.literal(text).setStyle(Style.EMPTY.withColor(TextColor.parseColor(color)));
    }

    @Override
    public void say(String message, String color) {
        server.getPlayerList().broadcastSystemMessage(text("\u2694 ", "red").append(text(message, color)), false);
    }

    @Override
    public void title(String title, String subtitle, String color) {
        for (ServerPlayer player : everybody()) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(0, title.length() < 3 ? 25 : 60, 10));
            player.connection.send(new ClientboundSetSubtitleTextPacket(text(subtitle, "yellow")));
            player.connection.send(new ClientboundSetTitleTextPacket(text(title, color).withStyle(s -> s.withBold(true))));
        }
    }

    @Override
    public void sound(String name, double pitch) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(new ResourceLocation(name));
        if (sound != null) {
            everybody().forEach(p -> p.playNotifySound(sound, SoundSource.MASTER, 1, (float) pitch));
        }
    }

    @Override
    public void bar(String text, double part) {
        bar.setName(text(text, "red"));
        bar.setProgress((float) Math.max(0, Math.min(1, part)));
        everybody().forEach(bar::addPlayer);
        bar.setVisible(true);
    }

    @Override
    public void hideBar() {
        bar.setVisible(false);
        bar.removeAllPlayers();
    }
}
