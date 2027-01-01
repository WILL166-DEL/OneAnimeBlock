package com.oneanimeblock;

import java.util.LinkedHashSet;
import java.util.Set;

/** Everything the game remembers. It is saved with the world by {@link ProgressData}. */
public class Progress {
    public boolean on;
    public String dimension = "minecraft:overworld";
    public int x, y, z;
    public int total, count, arc, wait, radius;
    public boolean warned;
    /** Seconds until the next deathmatch. Below 0 the clock is not running yet. */
    public int matchIn = -1;
    public final Set<String> seenAnime = new LinkedHashSet<>();
    public final Set<String> seenCore = new LinkedHashSet<>();

    public void begin(String dimension, int x, int y, int z) {
        this.on = true;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        total = count = arc = wait = radius = 0;
        warned = false;
    }

    public String at() {
        return x + " " + y + " " + z;
    }
}
