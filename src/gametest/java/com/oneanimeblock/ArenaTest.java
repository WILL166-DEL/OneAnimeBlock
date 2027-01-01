package com.oneanimeblock;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Plays a whole deathmatch with three players in a real Minecraft server. */
@GameTestHolder(OneAnimeBlock.ID)
@PrefixGameTestTemplate(false)
public class ArenaTest {
    private static final List<ServerPlayer> PLAYERS = new ArrayList<>();

    private static ServerPlayer join(MinecraftServer server, String name) {
        ServerPlayer player = new ServerPlayer(server, server.overworld(), new GameProfile(UUID.randomUUID(), name));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player);
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(server.overworld(), 100 + PLAYERS.size(), 200, 7, 45, 10);
        PLAYERS.add(player);
        return player;
    }

    private static void check(boolean good, String what) {
        System.out.println((good ? "[arena test] ok: " : "[arena test] WRONG: ") + what);
        if (!good) {
            throw new IllegalStateException(what);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void match(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Deathmatch match = OneAnimeBlock.match();
        ArenaWorld arena = OneAnimeBlock.arena();
        check(arena.level() != null, "the arena dimension exists");
        // Plants, snow and grass change 100 times faster than normal, to show what would change over time
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamerule randomTickSpeed 300");
        ServerPlayer a = join(server, "Aki"), b = join(server, "Ben"), c = join(server, "Cho");
        b.setGameMode(GameType.CREATIVE);
        a.getInventory().add(new ItemStack(Items.DIAMOND_SWORD));
        check(server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "oneblock deathmatch start") == 1, "the start command");
        // The server only ticks players with a real connection, so that is done here
        helper.onEachTick(() -> PLAYERS.forEach(ServerPlayer::doTick));

        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(match.state() == Deathmatch.State.READY, "countdown"))
            .thenExecute(() -> {
                int wrong = arena.differences();
                check(wrong == 0, "the finished arena matches the design, differences: " + wrong);
                for (ServerPlayer p : PLAYERS) {
                    check(p.level() == arena.level() && p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE, p.getGameProfile().getName() + " is in the arena at " + p.position());
                    check(Math.abs(Math.hypot(p.getX(), p.getZ()) - 33) < 0.1 && p.level().noCollision(p), "free place on the ring");
                }
                check(a.distanceTo(b) > 50, "players start far apart");
                check(!a.hurt(a.damageSources().playerAttack(b), 5), "no damage before the fight");
            })
            .thenIdle(100)
            .thenExecute(() -> PLAYERS.forEach(p -> check(Math.abs(p.getY() + 60) < 0.01 && p.onGround(), "stands on the floor at " + p.position())))
            .thenWaitUntil(() -> helper.assertTrue(match.state() == Deathmatch.State.FIGHT, "ready"))
            .thenExecute(() -> {
                double before = arena.level().getWorldBorder().getSize();
                check(before > 78 && before <= 80, "the border starts at " + before);
                check(server.overworld().getWorldBorder().getSize() > 1000000, "the One Block world has no small border");
                a.invulnerableTime = 0;
                check(a.hurt(a.damageSources().playerAttack(b), 5), "players can hurt each other");
                a.invulnerableTime = 0;
                a.hurt(a.damageSources().playerAttack(b), 1000);
                check(a.isAlive() && a.isSpectator() && a.getInventory().contains(new ItemStack(Items.DIAMOND_SWORD)), "the loser watches and keeps the items");
            })
            .thenIdle(200)
            .thenExecute(() -> {
                // This server runs faster than the clock that the border uses
                try {
                    Thread.sleep(8000);
                } catch (InterruptedException e) {
                    throw new IllegalStateException(e);
                }
                arena.level().getWorldBorder().tick();
                double now = arena.level().getWorldBorder().getSize();
                check(now < 78, "the border closes in: " + now);
                check(match.state() == Deathmatch.State.FIGHT, "two fighters go on");
                arena.level().explode(null, 0, -60, 5, 6, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
                check(arena.differences() == 0, "explosions, lava and water leave the arena unchanged");
                c.teleportTo(arena.level(), 39.9, -60, 0.5, 0, 0);
                c.teleportTo(arena.level(), 45, -60, 0.5, 0, 0);
            })
            .thenIdle(40)
            .thenExecute(() -> {
                check(c.getHealth() < c.getMaxHealth() || c.isSpectator(), "outside the border hurts, health " + c.getHealth());
                c.invulnerableTime = 0;
                c.hurt(c.damageSources().playerAttack(b), 1000);
            })
            .thenWaitUntil(() -> helper.assertTrue(match.state() == Deathmatch.State.OVER, "fight"))
            .thenWaitUntil(() -> helper.assertTrue(match.state() == Deathmatch.State.WAITING, "over"))
            .thenExecute(() -> {
                ServerLevel home = server.overworld();
                for (ServerPlayer p : PLAYERS) {
                    check(p.level() == home && Math.abs(p.getZ() - 7) < 0.1 && p.getX() > 99, p.getGameProfile().getName() + " is home at " + p.position());
                }
                check(a.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && b.gameMode.getGameModeForPlayer() == GameType.CREATIVE, "old game modes are back");
                check(b.getInventory().contains(new ItemStack(Items.DIAMOND)), "the winner has the prize");
                check(ProgressData.get(server).homes.isEmpty(), "nobody is left behind");
                // drawing again must repair damage
                arena.level().setBlock(new BlockPos(0, -61, 0), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 3);
                arena.startDrawing();
                while (!arena.drawNext()) {
                    Thread.onSpinWait();
                }
                check(arena.differences() == 0, "the arena repairs itself");
            })
            .thenSucceed();
    }
}
