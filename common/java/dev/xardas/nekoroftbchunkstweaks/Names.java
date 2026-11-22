package dev.xardas.nekoroftbchunkstweaks;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

import java.util.Locale;

/**
 * Readable names for things whose mod has no translation (Dynamic Trees leaves show as
 * "block.dtbop.jacaranda_leaves"): the last part of the key, with spaces and capitals.
 */
public final class Names {

    private Names() {
    }

    /** I18n.get with a readable fallback instead of the raw key. */
    public static String translate(String key, Object... args) {
        String text = I18n.get(key, args);
        return text.equals(key) ? fromKey(key) : text;
    }

    public static Component block(Block block) {
        String key = block.getDescriptionId();
        return I18n.exists(key) ? block.getName() : Component.literal(fromKey(key));
    }

    /** "block.dtbop.jacaranda_leaves" -> "Jacaranda Leaves" */
    static String fromKey(String key) {
        String last = key.substring(key.lastIndexOf('.') + 1);
        StringBuilder out = new StringBuilder();
        for (String word : last.split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return out.isEmpty() ? key : out.toString();
    }
}
