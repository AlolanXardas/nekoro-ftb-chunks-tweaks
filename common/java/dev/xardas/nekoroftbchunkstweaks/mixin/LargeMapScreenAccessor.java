package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel;
import dev.ftb.mods.ftbchunks.client.map.MapDimension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = LargeMapScreen.class, remap = false)
public interface LargeMapScreenAccessor {

    @Accessor("regionPanel")
    RegionMapPanel nekoroftbchunkstweaks$regionPanel();

    @Accessor("dimension")
    MapDimension nekoroftbchunkstweaks$dimension();
}
