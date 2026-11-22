package dev.xardas.nekoroftbchunkstweaks;

import dev.ftb.mods.ftbchunks.client.FTBChunksClientConfig;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.ConfigValue;
import dev.ftb.mods.ftblibrary.snbt.config.BaseValue;
import dev.ftb.mods.ftblibrary.snbt.config.SNBTConfig;
import dev.ftb.mods.ftblibrary.snbt.config.StringListValue;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Our options, attached to the FTB Chunks client config (ConfigManagerMixin), so they are edited in
 * the FTB Chunks settings screen and saved in ftbchunks-client.snbt like FTB's own options.
 * Until the group is attached every option returns its default.
 */
public final class TweaksConfig {

    public static final String FTB_CHUNKS_CLIENT_CONFIG = "ftbchunks-client";

    private static boolean registered = false;

    private static final Option<BlockColorMode> BLOCK_COLORS = new Option<>(BlockColorMode.NEKORO);
    private static final Option<List<String>> CUSTOM_BLOCK_COLORS = new Option<>(List.of());
    private static StringListValue customBlockColorsValue;
    private static final Option<Boolean> MOB_ICONS = new Option<>(false);
    private static final Option<Integer> PREVIEW_SIZE = new Option<>(45);
    private static final Option<Double> PREVIEW_ZOOM = new Option<>(4D);

    private TweaksConfig() {
    }

    public static void onClientConfigRegistered(SNBTConfig config) {
        if (!FTB_CHUNKS_CLIENT_CONFIG.equals(config.key) || registered) {
            return;
        }
        registered = true;
        // Descriptions (tooltips) are in lang/en_us.json; comments go into ftbchunks-client.snbt.
        // FTB Chunks numbers its own groups from 0, so -1 puts ours at the top.
        SNBTConfig root = config.addGroup("nekoro_tweaks", -1);
        BLOCK_COLORS.bind(root.addEnum("block_colors", BlockColorMode.NAME_MAP, BLOCK_COLORS.fallback)
                .comment("ftb, ftb_custom, nekoro, nekoro_saturated or nekoro_textures"));
        customBlockColorsValue = root.addStringList("custom_block_colors", CUSTOM_BLOCK_COLORS.fallback);
        customBlockColorsValue.comment("Block id and color, e.g. \"minecraft:stone #7F7F7F\". Also set from the large map's right-click menu.");
        CUSTOM_BLOCK_COLORS.bind(customBlockColorsValue);
        MOB_ICONS.bind(root.addBoolean("auto_generated_icons", MOB_ICONS.fallback)
                .comment("Mobs without an icon (FTB's plain dot) show a picture of their model"));
        PREVIEW_SIZE.bind(root.addInt("preview_size", PREVIEW_SIZE.fallback, 20, 60)
                .comment("Size of the map preview next to these settings, in percent of the screen height"));
        PREVIEW_ZOOM.bind(root.addDouble("preview_zoom", PREVIEW_ZOOM.fallback, 1D, 8D)
                .comment("Zoom of the map preview; 1 shows 15 x 15 chunks around you"));
    }

    public static boolean mobIcons() {
        return MOB_ICONS.get();
    }

    /** @return 0.2 .. 0.6 */
    public static float previewSize() {
        return PREVIEW_SIZE.get() / 100F;
    }

    public static double previewZoom() {
        return PREVIEW_ZOOM.get();
    }

    public static BlockColorMode blockColors() {
        return BLOCK_COLORS.get();
    }

    public static List<String> customBlockColorLines() {
        return CUSTOM_BLOCK_COLORS.get();
    }

    public static Map<ResourceLocation, Integer> customBlockColors() {
        return parseCustomColors(customBlockColorLines());
    }

    /** Parses "namespace:path #RRGGBB" lines; broken lines are skipped. Later lines win. */
    public static Map<ResourceLocation, Integer> parseCustomColors(List<String> lines) {
        Map<ResourceLocation, Integer> map = new LinkedHashMap<>();
        for (String line : lines) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length != 2) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(parts[0]);
            Integer rgb = parseColor(parts[1]);
            if (id != null && rgb != null) {
                map.put(id, rgb);
            }
        }
        return map;
    }

    private static Integer parseColor(String text) {
        String hex = text.startsWith("#") ? text.substring(1) : text;
        if (hex.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static List<String> formatCustomColors(Map<ResourceLocation, Integer> colors) {
        List<String> lines = new ArrayList<>();
        colors.forEach((id, rgb) -> lines.add(id + " #" + String.format(Locale.ROOT, "%06X", rgb & 0xFFFFFF)));
        return lines;
    }

    /** Sets (rgb) or removes (null) the custom color of one block and saves the FTB Chunks config. */
    public static void setCustomColor(ResourceLocation id, Integer rgb) {
        Map<ResourceLocation, Integer> colors = customBlockColors();
        colors.remove(id);
        if (rgb != null) {
            colors.put(id, rgb);
        }
        setCustomColorLines(formatCustomColors(colors));
    }

    /** Replaces the whole list, saves the FTB Chunks config and redraws the map. */
    public static void setCustomColorLines(List<String> lines) {
        if (customBlockColorsValue == null) {
            return;
        }
        customBlockColorsValue.set(new ArrayList<>(lines));
        FTBChunksClientConfig.saveConfig();
        BlockColorTweaks.onConfigChanged();
    }

    /** Path of our list in FTB's settings screen, to open our editor instead of FTB's text list. */
    public static boolean isCustomColorsValue(String path) {
        return path.endsWith(".nekoro_tweaks.custom_block_colors");
    }

    /**
     * Sets the order of our options in the finished settings screen group (SNBTConfigMixin);
     * without it EditConfigScreen sorts them by name.
     */
    public static void applyDisplayOrder(SNBTConfig config, ConfigGroup parentGroup) {
        ConfigGroup group = null;
        for (BaseValue<?> child : config.get()) {
            Integer order = DISPLAY_ORDER.get(child);
            if (order == null) {
                continue;
            }
            if (group == null) {
                group = parentGroup.getOrCreateSubgroup(config.key);
            }
            for (ConfigValue<?> value : group.getValues()) {
                if (value.id.equals(child.key)) {
                    value.setOrder(order);
                }
            }
        }
    }

    private static final Map<BaseValue<?>, Integer> DISPLAY_ORDER = new IdentityHashMap<>();

    /** Value from the FTB Chunks config, or the default until the config is attached. */
    private static final class Option<T> {
        private final T fallback;
        private Supplier<T> value;

        private Option(T fallback) {
            this.fallback = fallback;
        }

        private void bind(BaseValue<T> configValue) {
            DISPLAY_ORDER.put(configValue, DISPLAY_ORDER.size());
            this.value = configValue::get;
        }

        private T get() {
            return value == null ? fallback : value.get();
        }
    }
}
