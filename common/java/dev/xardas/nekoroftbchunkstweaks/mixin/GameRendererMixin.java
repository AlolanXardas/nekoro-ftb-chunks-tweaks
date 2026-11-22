package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.xardas.nekoroftbchunkstweaks.MapRescan;
import dev.xardas.nekoroftbchunkstweaks.MobIcons;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Start of a frame: a safe moment to render one queued mob icon off screen. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"))
    private void nekoroftbchunkstweaks$mobIcons(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        MobIcons.renderQueued();
        MapRescan.tick();
    }
}
