package com.oneanimeblock;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Set;

/** Saves {@link Progress} in the world folder, in data/one_anime_block.dat. */
public class ProgressData extends SavedData {
    public final Progress progress = new Progress();

    public static ProgressData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ProgressData::load, ProgressData::new, "one_anime_block");
    }

    private static ProgressData load(CompoundTag tag) {
        ProgressData data = new ProgressData();
        Progress p = data.progress;
        p.on = tag.getBoolean("on");
        p.dimension = tag.getString("dimension");
        p.x = tag.getInt("x");
        p.y = tag.getInt("y");
        p.z = tag.getInt("z");
        p.total = tag.getInt("total");
        p.count = tag.getInt("count");
        p.arc = tag.getInt("arc");
        p.wait = tag.getInt("wait");
        p.radius = tag.getInt("radius");
        p.warned = tag.getBoolean("warned");
        read(tag, "seen_anime", p.seenAnime);
        read(tag, "seen_core", p.seenCore);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        Progress p = progress;
        tag.putBoolean("on", p.on);
        tag.putString("dimension", p.dimension);
        tag.putInt("x", p.x);
        tag.putInt("y", p.y);
        tag.putInt("z", p.z);
        tag.putInt("total", p.total);
        tag.putInt("count", p.count);
        tag.putInt("arc", p.arc);
        tag.putInt("wait", p.wait);
        tag.putInt("radius", p.radius);
        tag.putBoolean("warned", p.warned);
        tag.put("seen_anime", write(p.seenAnime));
        tag.put("seen_core", write(p.seenCore));
        return tag;
    }

    private static void read(CompoundTag tag, String key, Set<String> into) {
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            into.add(list.getString(i));
        }
    }

    private static ListTag write(Set<String> from) {
        ListTag list = new ListTag();
        for (String s : from) {
            list.add(StringTag.valueOf(s));
        }
        return list;
    }
}
