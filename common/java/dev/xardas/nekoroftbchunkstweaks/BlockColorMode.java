package dev.xardas.nekoroftbchunkstweaks;

import dev.ftb.mods.ftblibrary.config.NameMap;
import net.minecraft.network.chat.Component;

/** How blocks get their map colors. Each mode looks different on purpose (user, 2026-11-22). */
public enum BlockColorMode {
    /** Exactly FTB Chunks, as if this mod were not installed. */
    FTB("ftb", false, false, false, false),
    /** FTB Chunks plus the player's custom block colors. */
    FTB_CUSTOM("ftb_custom", true, false, false, false),
    /** FTB's hand-picked colors stay; every other block, untinted leaves and modded flowers get texture colors. */
    NEKORO("nekoro", true, true, false, false),
    /** Like NEKORO, with much stronger texture colors. */
    NEKORO_SATURATED("nekoro_saturated", true, true, false, true),
    /** Texture colors for every block, also the ones FTB has hand-picked colors for. */
    NEKORO_TEXTURES("nekoro_textures", true, true, true, false);

    public static final NameMap<BlockColorMode> NAME_MAP = NameMap.of(NEKORO, values())
            .id(mode -> mode.id)
            .name(mode -> Component.translatable("nekoroftbchunkstweaks.block_colors." + mode.id))
            .create();

    public final String id;
    public final boolean customColors;
    public final boolean textureColors;
    /** Texture colors also replace the colors from ftbchunks_block_colors.json files. */
    public final boolean overrideFiles;
    public final boolean saturated;

    BlockColorMode(String id, boolean customColors, boolean textureColors, boolean overrideFiles, boolean saturated) {
        this.id = id;
        this.customColors = customColors;
        this.textureColors = textureColors;
        this.overrideFiles = overrideFiles;
        this.saturated = saturated;
    }
}
