package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.ui.PanelScrollBar;
import dev.ftb.mods.ftblibrary.ui.misc.AbstractThreePanelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = AbstractThreePanelScreen.class, remap = false)
public interface AbstractThreePanelScreenAccessor {

    @Accessor("scrollBar")
    PanelScrollBar nekoroftbchunkstweaks$scrollBar();
}
