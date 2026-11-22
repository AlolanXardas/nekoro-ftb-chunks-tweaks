package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.xardas.nekoroftbchunkstweaks.ConfigPreview;
import dev.xardas.nekoroftbchunkstweaks.ConfigScreenMemory;
import dev.xardas.nekoroftbchunkstweaks.ConfigSearch;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = EditConfigScreen.class, remap = false)
public class EditConfigScreenMixin {

    @Shadow
    @Final
    private List<Widget> allConfigButtons;

    /** "Collapse all" / "Expand all" are remembered like single clicks. */
    @Inject(method = "toggleAll(Z)V", at = @At("TAIL"))
    private void nekoroftbchunkstweaks$rememberAll(boolean collapsed, CallbackInfo ci) {
        for (Widget widget : allConfigButtons) {
            if (widget instanceof EditConfigScreen.ConfigGroupButton button && button instanceof ConfigGroupButtonAccessor access) {
                ConfigScreenMemory.setCollapsed(access.nekoroftbchunkstweaks$group(), collapsed);
            }
        }
    }

    /** The FTB Chunks settings leave room on the left for the map preview. */
    @Inject(method = "onInit()Z", at = @At("RETURN"))
    private void nekoroftbchunkstweaks$roomForPreview(CallbackInfoReturnable<Boolean> cir) {
        EditConfigScreen screen = (EditConfigScreen) (Object) this;
        if (screen instanceof EditConfigScreenAccessor config && ConfigPreview.isFtbChunks(config.nekoroftbchunkstweaks$group())) {
            // Never narrower than option names + values + scroll bar, or values get cut off (GUI scale 4);
            // the preview gets whatever room is left, or hides.
            int needed = Math.max(176, config.nekoroftbchunkstweaks$widestKey()
                    + Math.min(config.nekoroftbchunkstweaks$widestValue(), ConfigPreview.VALUE_WIDTH) + 40);
            int wanted = screen.getWindow().getGuiScaledWidth() - 2 * ConfigPreview.reserved(screen);
            if (screen.width > wanted) {
                screen.setWidth(Math.min(screen.width, Math.max(needed, wanted)));
            }
            // No blur behind it, so the real minimap in its corner shows the minimap settings live.
            screen.setRenderBlur(false);
        }
    }

    @Inject(method = "doAccept()V", at = @At("HEAD"))
    private void nekoroftbchunkstweaks$accept(CallbackInfo ci) {
        ConfigPreview.accepted((EditConfigScreen) (Object) this);
    }

    @Inject(method = "reallyCancel()V", at = @At("HEAD"))
    private void nekoroftbchunkstweaks$cancel(CallbackInfo ci) {
        ConfigPreview.cancelled((EditConfigScreen) (Object) this);
    }

    /** FTB collapses/expands all groups on - and = (+); not while those are typed into the search box. */
    @Inject(method = "keyPressed(Ldev/ftb/mods/ftblibrary/ui/input/Key;)Z", at = @At("HEAD"), cancellable = true)
    private void nekoroftbchunkstweaks$typing(Key key, CallbackInfoReturnable<Boolean> cir) {
        if (ConfigSearch.isFocused((EditConfigScreen) (Object) this)
                && (key.is(GLFW.GLFW_KEY_MINUS) || key.is(GLFW.GLFW_KEY_EQUAL)
                || key.is(GLFW.GLFW_KEY_KP_SUBTRACT) || key.is(GLFW.GLFW_KEY_KP_ADD))) {
            cir.setReturnValue(true);
        }
    }
}
