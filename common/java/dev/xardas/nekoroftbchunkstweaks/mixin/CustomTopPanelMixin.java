package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.TextField;
import dev.xardas.nekoroftbchunkstweaks.ConfigSearch;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The top bar of FTB Library's settings screen (title, expand/collapse all): gets the search box. */
@Mixin(targets = "dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen$CustomTopPanel", remap = false)
public class CustomTopPanelMixin {

    @Shadow
    @Final
    private TextField titleLabel;

    @Inject(method = "addWidgets()V", at = @At("TAIL"))
    private void nekoroftbchunkstweaks$addSearch(CallbackInfo ci) {
        Panel panel = (Panel) (Object) this;
        if (panel.getGui() instanceof EditConfigScreen screen) {
            panel.add(ConfigSearch.box(screen, panel));
        }
    }

    @Inject(method = "alignWidgets()V", at = @At("TAIL"))
    private void nekoroftbchunkstweaks$alignSearch(CallbackInfo ci) {
        Panel panel = (Panel) (Object) this;
        if (panel.getGui() instanceof EditConfigScreen screen && screen instanceof EditConfigScreenAccessor access) {
            // FTB puts its two buttons 38 pixels from the right edge when there are several groups.
            int rightLimit = access.nekoroftbchunkstweaks$groupSize() > 1 ? panel.width - 42 : panel.width - 4;
            ConfigSearch.align(ConfigSearch.box(screen, panel), titleLabel.posX + titleLabel.width, rightLimit, panel.height);
        }
    }
}
