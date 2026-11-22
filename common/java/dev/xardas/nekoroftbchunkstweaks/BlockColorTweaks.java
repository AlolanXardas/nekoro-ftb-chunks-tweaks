package dev.xardas.nekoroftbchunkstweaks;

import dev.ftb.mods.ftbchunks.client.map.MapManager;
import dev.ftb.mods.ftbchunks.client.map.color.BlockColor;
import dev.ftb.mods.ftbchunks.client.map.color.BlockColors;
import dev.ftb.mods.ftbchunks.client.map.color.CustomBlockColor;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.xardas.nekoroftbchunkstweaks.mixin.MapManagerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerPotBlock;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Block colors on the map.
 *
 * FTB Chunks stores only block ids in its map data and asks ColorMapLoader.getBlockColor(id) for the
 * color when it draws a region (MapManager caches the answer per block). ColorMapLoaderMixin passes
 * every answer through {@link #adjust}, so a change here shows on the whole explored map after the
 * cache is cleared and the regions are drawn again ({@link #refreshMap}).
 *
 * FTB gives blocks without an entry in any ftbchunks_block_colors.json their vanilla map color,
 * which for most modded blocks is a generic one. We replace only such plain colors; FTB's special
 * ones (ignored, grass, foliage, water) stay, so their biome tinting keeps working.
 */
public final class BlockColorTweaks {

    /** Blocks that have an entry in some ftbchunks_block_colors.json (FTB Chunks, its addons, resource packs). */
    private static volatile Set<ResourceLocation> fromFiles = Set.of();
    private static final Map<ResourceLocation, Optional<BlockColor>> TEXTURE_COLORS = new ConcurrentHashMap<>();
    private static volatile Map<ResourceLocation, Integer> custom = Map.of();
    private static volatile BlockColorMode mode = BlockColorMode.NEKORO;
    private static String appliedState = null;

    private BlockColorTweaks() {
    }

    /** ColorMapLoader has (re)loaded the files: resource packs may have changed textures too. */
    public static void onColorMapLoaded(Set<String> keys) {
        Set<ResourceLocation> ids = new HashSet<>();
        for (String key : keys) {
            ResourceLocation id = key.startsWith("#") ? null : ResourceLocation.tryParse(key);
            if (id != null) {
                ids.add(id);
            }
        }
        fromFiles = Set.copyOf(ids);
        TEXTURE_COLORS.clear();
        appliedState = null;
        readConfig();
    }

    /** The FTB Chunks client config was saved; redraws the map only if our options changed. */
    public static void onConfigChanged() {
        if (readConfig()) {
            Minecraft.getInstance().execute(BlockColorTweaks::refreshMap);
        }
    }

    /** @return true if the options differ from the ones used so far */
    private static boolean readConfig() {
        String state = TweaksConfig.blockColors().id + "|" + String.join("\n", TweaksConfig.customBlockColorLines());
        if (state.equals(appliedState)) {
            return false;
        }
        appliedState = state;
        mode = TweaksConfig.blockColors();
        custom = Map.copyOf(TweaksConfig.customBlockColors());
        return true;
    }

    public static boolean hasCustomColor(ResourceLocation id) {
        return custom.containsKey(id);
    }

    /** @param ftb the color FTB Chunks chose for the block */
    public static BlockColor adjust(ResourceLocation id, BlockColor ftb) {
        if (id == null) {
            return ftb;
        }
        if (appliedState == null) {
            readConfig();
        }
        BlockColorMode mode = BlockColorTweaks.mode;
        if (mode.customColors) {
            Integer rgb = custom.get(id);
            if (rgb != null) {
                return new CustomBlockColor(Color4I.rgb(rgb));
            }
        }
        Block block = BuiltInRegistries.BLOCK.get(id);
        BlockColor color;
        if (ftb == BlockColors.IGNORED && !fromFiles.contains(id) && TextureColors.isFlower(block)) {
            // FTB also asks "ignored?" when it scans the terrain, and an ignored block never gets into
            // the map data (the ground under it does). If the answer depended on the mode, terrain
            // scanned in one mode would lack flowers in all others. So flowers FTB would skip are always
            // recorded: petal colors in the Nekoro modes, the biome's grass color (what FTB would show
            // under them) in the FTB modes.
            color = mode.textureColors
                    ? TEXTURE_COLORS.computeIfAbsent(id, key -> TextureColors.of(block)).orElse(BlockColors.GRASS)
                    : BlockColors.GRASS;
        } else {
            color = textureColor(mode, id, block, ftb);
        }
        // Saturated: every plain color, also FTB's own ones (biome colors: RenderMapImageTaskMixin).
        if (mode.saturated && color instanceof CustomBlockColor plain) {
            return new CustomBlockColor(TextureColors.saturate(plain.getColor()));
        }
        return color;
    }

    private static BlockColor textureColor(BlockColorMode mode, ResourceLocation id, Block block, BlockColor ftb) {
        if (!mode.textureColors || (!mode.overrideFiles && fromFiles.contains(id))) {
            return ftb;
        }
        // Plain colors, and FTB's grass/foliage, which it gives every LeavesBlock even when the game does
        // not tint it (purple jacaranda leaves would be drawn green). Other ignored blocks (grass,
        // torches...) and water stay as FTB has them.
        boolean plain = ftb instanceof CustomBlockColor;
        boolean biome = ftb == BlockColors.FOLIAGE || ftb == BlockColors.GRASS;
        if (!plain && !biome) {
            return ftb;
        }
        // FTB's own fixed colors for these are better than their thin textures.
        if (block instanceof FlowerPotBlock || block instanceof BaseRailBlock) {
            return ftb;
        }
        return TEXTURE_COLORS.computeIfAbsent(id, key -> TextureColors.of(block)).orElse(ftb);
    }

    public static BlockColorMode mode() {
        return mode;
    }

    /** Reads our options again and redraws the map, also when only FTB's own options changed (preview). */
    public static void refreshAll() {
        readConfig();
        refreshMap();
    }

    /** Clears FTB's per-block color cache and draws every loaded region again. Main thread only. */
    public static void refreshMap() {
        MapManager.getInstance().ifPresent(manager -> {
            if (manager instanceof MapManagerAccessor cache) {
                cache.nekoroftbchunkstweaks$blockColorCache().clear();
            }
            manager.updateAllRegions(false);
        });
    }
}
