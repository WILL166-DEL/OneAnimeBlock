package com.oneanimeblock;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The rules of the deathmatch. It talks to Minecraft only through {@link Arena}. Players are known by id. */
public class Deathmatch {
    /** What the rules need from the game. {@link ArenaWorld} is the real one. */
    public interface Arena {
        /** Everybody online who can fight, so no spectators. */
        List<String> fighters();

        boolean online(String id);

        /** In the arena dimension. */
        boolean inside(String id);

        /** Starts checking and redrawing the arena. */
        void startDrawing();

        /** Draws the next part. True once everything is drawn. */
        boolean drawNext();

        /** Removes items that lie around. */
        void clean();

        /** Remembers where the player is, then moves them to their place on the starting ring. */
        void enter(String id, double degrees);

        void watch(String id);

        /** Sends the player back to where they came from, with their old game mode. */
        void home(String id);

        void prize(String id);

        void hurt(String id, int percent);

        /** Lets players hurt each other, whatever the server's own rule is. False puts that rule back. */
        void allowPvp(boolean allow);

        /** The border closes to the given size in the given time. */
        void border(double size, int seconds);

        String name(String id);

        void say(String message, String color);

        void title(String title, String subtitle, String color);

        void sound(String name, double pitch);

        void bar(String text, double part);

        void hideBar();
    }

    public enum State { WAITING, READY, FIGHT, OVER }

    public static final double START_SIZE = 80, END_SIZE = 6;
    private static final int DRAW_AT = 15;

    private final Arena arena;
    private final Progress progress;
    private final Set<String> alive = new LinkedHashSet<>();
    private final Set<String> joined = new LinkedHashSet<>();
    private State state = State.WAITING;
    private boolean asked, solo, drawing, drawn;
    private int time, length, tries;
    private String winner;

    public Deathmatch(Progress progress, Arena arena) {
        this.progress = progress;
        this.arena = arena;
    }

    public State state() {
        return state;
    }

    public boolean running() {
        return state != State.WAITING;
    }

    public boolean fighting(String id) {
        return state == State.FIGHT && alive.contains(id);
    }

    public boolean takesPart(String id) {
        return running() && joined.contains(id);
    }

    // ------------------------------------------------------------ commands

    /** Starts a match in 10 seconds. With one player it is a practice round. */
    public boolean start() {
        if (running()) {
            return false;
        }
        asked = true;
        progress.matchIn = 11;
        return true;
    }

    public void stop(Settings settings) {
        if (running()) {
            arena.say("The deathmatch was stopped.", "yellow");
            end(settings);
        } else {
            reset(settings);
        }
    }

    // ------------------------------------------------------------ called by the game

    /** Called every tick. The arena is drawn a little at a time, so the game does not freeze. */
    public void tick() {
        if (drawing && arena.drawNext()) {
            drawing = false;
            drawn = true;
        }
    }

    public void second(Settings settings) {
        switch (state) {
            case WAITING -> waiting(settings);
            case READY -> ready(settings);
            case FIGHT -> fight();
            case OVER -> {
                if (--time <= 0) {
                    end(settings);
                }
            }
        }
    }

    /** A fighter lost all health. They keep their items and watch the rest. */
    public void defeated(String id, String by) {
        if (alive.remove(id) && state != State.OVER) {
            arena.say(by == null ? arena.name(id) + " is out!" : arena.name(id) + " was defeated by " + by + "!", "yellow");
        }
        arena.watch(id);
    }

    public void left(String id) {
        if (alive.remove(id) && state != State.OVER) {
            arena.say(arena.name(id) + " left the match.", "yellow");
        }
        joined.remove(id);
    }

    // ------------------------------------------------------------ parts

    private void waiting(Settings settings) {
        boolean timer = settings.matchMinutes() > 0 && progress.on;
        if (!asked && !timer) {
            progress.matchIn = -1;
            return;
        }
        List<String> fighters = arena.fighters();
        if (fighters.isEmpty()) {
            return;
        }
        if (!asked && (progress.matchIn < 0 || progress.matchIn > settings.matchMinutes() * 60)) {
            progress.matchIn = settings.matchMinutes() * 60;
        }
        if (!asked && fighters.size() < 2 && progress.matchIn <= 300) {
            // Alone, the clock waits for a second player
            progress.matchIn = 300;
            arena.hideBar();
            return;
        }
        int left = --progress.matchIn;
        if (left <= DRAW_AT && !drawing && !drawn) {
            drawing = true;
            arena.startDrawing();
        }
        if (left == 600 || left == 300) {
            arena.say("Deathmatch in " + left / 60 + " minutes!", "yellow");
        } else if (left == 60) {
            arena.say("Deathmatch in 1 minute, get ready!", "yellow");
            arena.sound("block.bell.use", 0.8);
        }
        if (left <= 0) {
            if (!drawn) {
                progress.matchIn = 1;
                if (++tries > 30) {
                    arena.say("The arena could not be made, so there is no deathmatch now.", "red");
                    reset(settings);
                }
                return;
            }
            launch(fighters);
            return;
        }
        if (left <= 300) {
            arena.bar("Deathmatch in " + clock(left), left / 300.0);
        }
        if (left <= 10) {
            arena.title(String.valueOf(left), "Deathmatch!", "gold");
            arena.sound("block.note_block.hat", 1);
        }
    }

    private void launch(List<String> fighters) {
        state = State.READY;
        time = 11;
        solo = fighters.size() == 1;
        winner = null;
        alive.clear();
        joined.clear();
        arena.clean();
        arena.border(START_SIZE, 0);
        for (int i = 0; i < fighters.size(); i++) {
            alive.add(fighters.get(i));
            joined.add(fighters.get(i));
            arena.enter(fighters.get(i), 360.0 * i / fighters.size());
        }
        arena.bar("Get ready!", 1);
        arena.say("Last fighter standing wins. The border closes in on the centre!", "yellow");
    }

    private void ready(Settings settings) {
        arena.clean();
        time--;
        if (time > 0) {
            if (time <= 5) {
                arena.title(String.valueOf(time), "", "gold");
                arena.sound("block.note_block.hat", 1.4);
            }
            return;
        }
        state = State.FIGHT;
        length = time = settings.matchBorderSeconds();
        arena.allowPvp(true);
        arena.border(END_SIZE, length);
        arena.title("FIGHT!", "", "red");
        arena.sound("entity.ender_dragon.growl", 1.3);
    }

    private void fight() {
        for (String id : new ArrayList<>(alive)) {
            if (!arena.online(id)) {
                left(id);
            } else if (!arena.inside(id)) {
                defeated(id, null);
            }
        }
        if (alive.isEmpty() || alive.size() == 1 && !solo) {
            finish();
            return;
        }
        time--;
        if (time > 0) {
            arena.bar("Fighters left: " + alive.size() + "   Border closes in " + clock(time), (double) time / length);
            if (time == 60) {
                arena.say("One minute until the border is closed!", "yellow");
            }
            return;
        }
        if (time == 0) {
            arena.title("SUDDEN DEATH", "", "dark_red");
            arena.bar("Sudden death!", 1);
        }
        for (String id : new ArrayList<>(alive)) {
            arena.hurt(id, time > -20 ? 4 : 20);
        }
    }

    private void finish() {
        state = State.OVER;
        time = 8;
        arena.allowPvp(false);
        arena.border(START_SIZE, 0);
        arena.bar("Match over", 1);
        if (solo) {
            arena.title("Practice over", "", "gold");
        } else if (alive.isEmpty()) {
            arena.title("Draw!", "", "gold");
        } else {
            winner = alive.iterator().next();
            arena.title(arena.name(winner), "wins the deathmatch!", "gold");
            arena.say(arena.name(winner) + " wins the deathmatch!", "gold");
            arena.sound("ui.toast.challenge_complete", 1);
        }
    }

    private void end(Settings settings) {
        arena.allowPvp(false);
        state = State.WAITING;
        for (String id : joined) {
            if (arena.online(id)) {
                arena.home(id);
            }
        }
        if (winner != null && arena.online(winner)) {
            arena.prize(winner);
        }
        arena.clean();
        alive.clear();
        joined.clear();
        winner = null;
        reset(settings);
    }

    private void reset(Settings settings) {
        asked = drawing = drawn = false;
        tries = 0;
        progress.matchIn = settings.matchMinutes() > 0 ? settings.matchMinutes() * 60 : -1;
        arena.hideBar();
    }

    private static String clock(int seconds) {
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }
}
