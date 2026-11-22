package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigValue;
import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.xardas.nekoroftbchunkstweaks.BlockColorsScreen;
import dev.xardas.nekoroftbchunkstweaks.TweaksConfig;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Clicking "Custom block colors" in the settings opens our editor instead of FTB's plain text list.
 * Like FTB's own editors it only changes the pending value; the settings screen's Accept saves it.
 */
@Mixin(targets = "dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen$ConfigEntryButton", remap = false)
public class ConfigEntryButtonMixin {

    @Shadow
    @Final
    private ConfigValue<?> configValue;

    @SuppressWarnings("unchecked")
    @Inject(method = "onClicked(Ldev/ftb/mods/ftblibrary/ui/input/MouseButton;)V", at = @At("HEAD"), cancellable = true)
    private void nekoroftbchunkstweaks$openEditor(MouseButton button, CallbackInfo ci) {
        if (!TweaksConfig.isCustomColorsValue(configValue.getPath()) || !(configValue.getValue() instanceof List<?> current)) {
            return;
        }
        Widget widget = (Widget) (Object) this;
        if (!(widget.getGui() instanceof EditConfigScreen settings)) {
            return;
        }
        ci.cancel();
        widget.playClickSound();
        List<String> lines = new ArrayList<>();
        current.forEach(line -> lines.add(String.valueOf(line)));
        new BlockColorsScreen(lines, edited -> {
            if (((ConfigValue<List<String>>) configValue).setCurrentValue(new ArrayList<>(edited))
                    && settings instanceof EditConfigScreenAccessor access) {
                access.nekoroftbchunkstweaks$setChanged(true);
            }
        }).openGui();
    }
}
