package com.oneanimeblock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Finds the items that the installed Legends mods have added. Nothing from those mods is copied here. */
public record LegendsItems(List<String> anime, List<String> core) {

    /**
     * @param mods  mod id -> display name of every installed mod
     * @param items the id of every item in the game
     */
    public static LegendsItems find(Map<String, String> mods, Collection<String> items, Settings settings) {
        Set<String> animeMods = new HashSet<>();
        Set<String> coreMods = new HashSet<>();
        mods.forEach((id, name) -> {
            String text = (id + " " + name).toLowerCase(Locale.ROOT);
            if (settings.extraModIds().contains(id) || text.contains("legends") && text.contains("anime")) {
                animeMods.add(id);
            } else if (text.contains("legends")) {
                coreMods.add(id);
            }
        });
        List<String> anime = new ArrayList<>();
        List<String> core = new ArrayList<>();
        for (String item : items) {
            if (settings.neverDrop().stream().anyMatch(item::contains)) {
                continue;
            }
            String mod = item.substring(0, item.indexOf(':'));
            if (animeMods.contains(mod)) {
                anime.add(item);
            } else if (coreMods.contains(mod)) {
                core.add(item);
            }
        }
        return new LegendsItems(List.copyOf(anime), List.copyOf(core));
    }
}
