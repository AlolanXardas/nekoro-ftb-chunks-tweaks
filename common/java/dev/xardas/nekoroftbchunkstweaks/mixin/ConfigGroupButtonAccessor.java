package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = EditConfigScreen.ConfigGroupButton.class, remap = false)
public interface ConfigGroupButtonAccessor {

    @Accessor("group")
    ConfigGroup nekoroftbchunkstweaks$group();
}
