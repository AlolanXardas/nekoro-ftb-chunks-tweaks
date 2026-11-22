package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.xardas.nekoroftbchunkstweaks.ConfigScreenMemory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A group header in FTB Library's settings screen: opens collapsed if it was collapsed last time. */
@Mixin(value = EditConfigScreen.ConfigGroupButton.class, remap = false)
public abstract class ConfigGroupButtonMixin {

    @Shadow
    @Final
    private ConfigGroup group;

    @Shadow
    private boolean collapsed;

    @Shadow
    public abstract void setCollapsed(boolean collapsed);

    @Inject(method = "<init>(Ldev/ftb/mods/ftblibrary/ui/Panel;Ldev/ftb/mods/ftblibrary/config/ConfigGroup;)V", at = @At("TAIL"))
    private void nekoroftbchunkstweaks$restore(Panel panel, ConfigGroup g, CallbackInfo ci) {
        Boolean remembered = ConfigScreenMemory.isCollapsed(group);
        if (remembered != null) {
            setCollapsed(remembered);
        }
    }

    @Inject(method = "onClicked(Ldev/ftb/mods/ftblibrary/ui/input/MouseButton;)V", at = @At("TAIL"))
    private void nekoroftbchunkstweaks$remember(MouseButton button, CallbackInfo ci) {
        ConfigScreenMemory.setCollapsed(group, collapsed);
    }
}
