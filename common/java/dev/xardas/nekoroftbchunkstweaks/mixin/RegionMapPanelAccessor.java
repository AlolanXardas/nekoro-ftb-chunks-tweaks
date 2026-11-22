package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The block under the cursor, which the panel works out every frame. */
@Mixin(value = RegionMapPanel.class, remap = false)
public interface RegionMapPanelAccessor {

    @Accessor("blockX")
    int nekoroftbchunkstweaks$blockX();

    @Accessor("blockZ")
    int nekoroftbchunkstweaks$blockZ();

    @Accessor("blockIndex")
    int nekoroftbchunkstweaks$blockIndex();
}
