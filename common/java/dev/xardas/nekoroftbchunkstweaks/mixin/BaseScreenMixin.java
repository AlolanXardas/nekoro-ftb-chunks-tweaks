package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.ContextMenu;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.xardas.nekoroftbchunkstweaks.BlockColorMenu;
import dev.xardas.nekoroftbchunkstweaks.ConfigPreview;
import dev.xardas.nekoroftbchunkstweaks.ConfigScreenMemory;
import dev.ftb.mods.ftblibrary.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Hooks in FTB Library's base screen, since the screens we care about do not override these methods:
 * our items in the large map's right-click menu, and the scroll position of settings screens.
 */
@Mixin(value = BaseScreen.class, remap = false)
public class BaseScreenMixin {

    @Inject(method = "openContextMenu(Ljava/util/List;)Ldev/ftb/mods/ftblibrary/ui/ContextMenu;", at = @At("HEAD"))
    private void nekoroftbchunkstweaks$addMenuItems(List<ContextMenuItem> items, CallbackInfoReturnable<ContextMenu> cir) {
        if ((Object) this instanceof LargeMapScreen screen) {
            BlockColorMenu.addItems(screen, items);
        }
    }

    @Inject(method = "onPostInit()V", at = @At("HEAD"))
    private void nekoroftbchunkstweaks$restoreScroll(CallbackInfo ci) {
        if ((Object) this instanceof EditConfigScreen screen && screen instanceof EditConfigScreenAccessor config
                && screen instanceof AbstractThreePanelScreenAccessor panels) {
            Double value = ConfigScreenMemory.scrollToRestore(screen, config.nekoroftbchunkstweaks$group());
            if (value != null) {
                panels.nekoroftbchunkstweaks$scrollBar().setValue(value);
            }
        }
    }

    /** The map preview next to the FTB Chunks settings. GuiGraphics is a game class, so this one is remapped. */
    @Inject(method = "drawForeground(Lnet/minecraft/client/gui/GuiGraphics;Ldev/ftb/mods/ftblibrary/ui/Theme;IIII)V",
            at = @At("TAIL"), remap = true)
    private void nekoroftbchunkstweaks$preview(GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        if ((Object) this instanceof EditConfigScreen screen && screen instanceof EditConfigScreenAccessor config
                && ConfigPreview.isFtbChunks(config.nekoroftbchunkstweaks$group())) {
            ConfigPreview.draw(screen, config.nekoroftbchunkstweaks$group(), graphics, theme, x, y);
        }
    }

    /** The FTB Chunks settings move right when the preview needs the room (ConfigPreview.screenX). */
    @Inject(method = "getX()I", at = @At("HEAD"), cancellable = true)
    private void nekoroftbchunkstweaks$roomForPreview(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof EditConfigScreen screen && screen instanceof EditConfigScreenAccessor config
                && ConfigPreview.isFtbChunks(config.nekoroftbchunkstweaks$group())) {
            Integer x = ConfigPreview.screenX(screen);
            if (x != null) {
                cir.setReturnValue(x);
            }
        }
    }

    @Inject(method = "onClosed()V", at = @At("HEAD"))
    private void nekoroftbchunkstweaks$saveScroll(CallbackInfo ci) {
        if ((Object) this instanceof EditConfigScreen screen && screen instanceof EditConfigScreenAccessor config
                && screen instanceof AbstractThreePanelScreenAccessor panels) {
            ConfigScreenMemory.saveScroll(config.nekoroftbchunkstweaks$group(), panels.nekoroftbchunkstweaks$scrollBar().getValue());
        }
    }
}
