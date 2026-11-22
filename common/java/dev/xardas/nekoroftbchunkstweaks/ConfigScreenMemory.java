package dev.xardas.nekoroftbchunkstweaks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * FTB Library's settings screen (EditConfigScreen) forgets collapsed groups and the scroll position
 * when it closes, e.g. when you leave it to look at the map. We remember both, also between game
 * sessions, in local/nekoroftbchunkstweaks/settings_screen.json (screen state, not settings).
 * Keys are config group paths, so this works for every mod that uses FTB Library's screen.
 */
public final class ConfigScreenMemory {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Map<String, Boolean> collapsed;
    private static Map<String, Double> scroll;
    /** Screens whose scroll position was already restored; later re-inits (window resize) keep theirs. */
    private static final Set<Object> RESTORED = Collections.newSetFromMap(new WeakHashMap<>());

    private ConfigScreenMemory() {
    }

    public static void setCollapsed(ConfigGroup group, boolean value) {
        load();
        if (!Boolean.valueOf(value).equals(collapsed.put(group.getPath(), value))) {
            save();
        }
    }

    /** @return null if the group was never collapsed or expanded */
    public static Boolean isCollapsed(ConfigGroup group) {
        load();
        return collapsed.get(group.getPath());
    }

    public static void saveScroll(ConfigGroup screenGroup, double value) {
        load();
        if (!Double.valueOf(value).equals(scroll.put(screenGroup.getPath(), value))) {
            save();
        }
    }

    /** @return the saved scroll value the first time a screen asks, otherwise null */
    public static Double scrollToRestore(Object screen, ConfigGroup screenGroup) {
        if (!RESTORED.add(screen)) {
            return null;
        }
        load();
        return scroll.get(screenGroup.getPath());
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("local/nekoroftbchunkstweaks/settings_screen.json");
    }

    private static void load() {
        if (collapsed != null) {
            return;
        }
        collapsed = new HashMap<>();
        scroll = new HashMap<>();
        Path file = file();
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            if (json.has("collapsed")) {
                json.getAsJsonObject("collapsed").entrySet().forEach(e -> collapsed.put(e.getKey(), e.getValue().getAsBoolean()));
            }
            if (json.has("scroll")) {
                json.getAsJsonObject("scroll").entrySet().forEach(e -> scroll.put(e.getKey(), e.getValue().getAsDouble()));
            }
        } catch (Exception e) {
            LOGGER.warn("Could not read {}, starting fresh", file, e);
        }
    }

    private static void save() {
        JsonObject json = new JsonObject();
        JsonObject c = new JsonObject();
        collapsed.forEach(c::addProperty);
        JsonObject s = new JsonObject();
        scroll.forEach(s::addProperty);
        json.add("collapsed", c);
        json.add("scroll", s);
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
        } catch (Exception e) {
            LOGGER.warn("Could not write {}", file, e);
        }
    }
}
