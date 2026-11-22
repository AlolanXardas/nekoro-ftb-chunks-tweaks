package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.ui.Widget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(value = EditConfigScreen.class, remap = false)
public interface EditConfigScreenAccessor {

    @Accessor("group")
    ConfigGroup nekoroftbchunkstweaks$group();

    @Accessor("allConfigButtons")
    List<Widget> nekoroftbchunkstweaks$allConfigButtons();

    @Accessor("groupSize")
    int nekoroftbchunkstweaks$groupSize();

    @Accessor("widestKey")
    int nekoroftbchunkstweaks$widestKey();

    @Accessor("widestValue")
    int nekoroftbchunkstweaks$widestValue();

    /** Makes the settings screen ask about unsaved changes, like after FTB's own editors. */
    @Accessor("changed")
    void nekoroftbchunkstweaks$setChanged(boolean changed);
}
