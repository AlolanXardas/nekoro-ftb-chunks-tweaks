package dev.xardas.nekoroftbchunkstweaks;

import dev.ftb.mods.ftbchunks.ColorMapLoader;
import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftbchunks.client.map.MapDimension;
import dev.ftb.mods.ftbchunks.client.map.MapRegion;
import dev.ftb.mods.ftbchunks.client.map.MapRegionData;
import dev.ftb.mods.ftbchunks.client.map.color.BlockColor;
import dev.ftb.mods.ftbchunks.client.map.color.CustomBlockColor;
import dev.ftb.mods.ftblibrary.config.ColorConfig;
import dev.ftb.mods.ftblibrary.ui.ColorSelectorPanel;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.math.XZ;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.xardas.nekoroftbchunkstweaks.mixin.LargeMapScreenAccessor;
import dev.xardas.nekoroftbchunkstweaks.mixin.RegionMapPanelAccessor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/** "Block color" and "Reset block color" in the large map's right-click menu, for the block under the cursor. */
public final class BlockColorMenu {

    /** The first item of FTB's map menu; other menus of the large map (e.g. dimensions) do not get ours. */
    private static final String ADD_WAYPOINT_KEY = "ftbchunks.gui.add_waypoint";

    private BlockColorMenu() {
    }

    public static void addItems(LargeMapScreen screen, List<ContextMenuItem> items) {
        if (items.isEmpty() || !(items.get(0).getTitle().getContents() instanceof TranslatableContents title)
                || !ADD_WAYPOINT_KEY.equals(title.getKey())) {
            return;
        }
        // Plain FTB ignores custom colors, so setting one there would do nothing visible.
        if (!BlockColorTweaks.mode().customColors) {
            return;
        }
        Block block = blockUnderCursor(screen);
        if (block == null || block == Blocks.AIR) {
            return;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        items.add(new ContextMenuItem(Component.translatable("nekoroftbchunkstweaks.menu.block_color", Names.block(block)),
                Icons.COLOR_RGB, button -> openColorPicker(screen, id)));
        if (BlockColorTweaks.hasCustomColor(id)) {
            items.add(new ContextMenuItem(Component.translatable("nekoroftbchunkstweaks.menu.reset_block_color"),
                    Icons.UNDO, button -> TweaksConfig.setCustomColor(id, null)));
        }
        items.add(new ContextMenuItem(Component.translatable("nekoroftbchunkstweaks.menu.all_block_colors"),
                Icons.SETTINGS, button -> BlockColorsScreen.openForConfig()));
    }

    private static Block blockUnderCursor(LargeMapScreen screen) {
        // The accessors are missing if FTB renamed these fields; then there is simply no menu item.
        if (!(screen instanceof LargeMapScreenAccessor map)
                || !(map.nekoroftbchunkstweaks$regionPanel() instanceof RegionMapPanelAccessor panel)) {
            return null;
        }
        MapDimension dimension = map.nekoroftbchunkstweaks$dimension();
        int x = panel.nekoroftbchunkstweaks$blockX();
        int z = panel.nekoroftbchunkstweaks$blockZ();
        MapRegion region = dimension.getRegions().get(XZ.regionFromBlock(x, z));
        MapRegionData data = region == null ? null : region.getData();
        if (data == null) {
            return null;
        }
        return dimension.getManager().getBlock(data.getBlockIndex(panel.nekoroftbchunkstweaks$blockIndex()));
    }

    private static void openColorPicker(LargeMapScreen screen, ResourceLocation id) {
        ColorConfig config = new ColorConfig();
        BlockColor current = ColorMapLoader.getBlockColor(id);
        config.setValue(current instanceof CustomBlockColor custom ? custom.getColor() : Color4I.WHITE);
        ColorSelectorPanel.popupAtMouse(screen, config, accepted -> {
            if (accepted) {
                TweaksConfig.setCustomColor(id, config.getValue().rgb());
            }
        });
    }
}
