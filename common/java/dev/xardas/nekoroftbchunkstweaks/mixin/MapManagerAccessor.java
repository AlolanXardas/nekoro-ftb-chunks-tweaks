package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftbchunks.client.map.MapManager;
import dev.ftb.mods.ftbchunks.client.map.color.BlockColor;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** FTB's per-block color cache, cleared when our colors change. */
@Mixin(value = MapManager.class, remap = false)
public interface MapManagerAccessor {

    @Accessor("blockIdToColCache")
    Int2ObjectOpenHashMap<BlockColor> nekoroftbchunkstweaks$blockColorCache();
}
