package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** One option row of FTB Library's settings screen (a private class there). */
@Mixin(targets = "dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen$ConfigEntryButton", remap = false)
public interface ConfigEntryButtonAccessor {

    @Accessor("configValue")
    ConfigValue<?> nekoroftbchunkstweaks$configValue();
}
