package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.xardas.nekoroftbchunkstweaks.ConfigSearch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The option list of FTB Library's settings screen: filtered while the search box has text. */
@Mixin(targets = "dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen$ConfigPanel", remap = false)
public class ConfigPanelMixin {

    @Inject(method = "addWidgets()V", at = @At("HEAD"), cancellable = true)
    private void nekoroftbchunkstweaks$filter(CallbackInfo ci) {
        Panel panel = (Panel) (Object) this;
        if (!(panel.getGui() instanceof EditConfigScreen screen) || !(screen instanceof EditConfigScreenAccessor access)) {
            return;
        }
        String query = ConfigSearch.query(screen);
        if (query.isEmpty()) {
            return;
        }
        ci.cancel();
        // FTB's list is: spacer, group header, its options, spacer, next header, ...
        Widget spacer = null;
        Widget header = null;
        boolean headerShown = false;
        for (Widget widget : access.nekoroftbchunkstweaks$allConfigButtons()) {
            if (widget instanceof EditConfigScreen.ConfigGroupButton) {
                header = widget;
                headerShown = false;
            } else if (widget instanceof ConfigEntryButtonAccessor entry) {
                if (!ConfigSearch.matches(entry.nekoroftbchunkstweaks$configValue(), query)) {
                    continue;
                }
                if (!headerShown && header != null) {
                    if (spacer != null) {
                        panel.add(spacer);
                    }
                    panel.add(header);
                    headerShown = true;
                }
                panel.add(widget);
            } else {
                spacer = widget;
            }
        }
    }
}
