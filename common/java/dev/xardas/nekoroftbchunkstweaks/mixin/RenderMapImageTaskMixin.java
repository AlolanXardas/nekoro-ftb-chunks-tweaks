package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftbchunks.client.map.BiomeBlendMode;
import dev.ftb.mods.ftbchunks.client.map.RenderMapImageTask;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.xardas.nekoroftbchunkstweaks.BlockColorTweaks;
import dev.xardas.nekoroftbchunkstweaks.TextureColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Grass, foliage and water colors come from the biome, blended by FTB in this one method, not from
 * block colors. Nekoro Saturated makes them stronger too, so the whole map changes, not only blocks.
 */
@Mixin(value = RenderMapImageTask.class, remap = false)
public class RenderMapImageTaskMixin {

    @Inject(method = "getColor(Ldev/ftb/mods/ftbchunks/client/map/BiomeBlendMode;[[III)Ldev/ftb/mods/ftblibrary/icon/Color4I;",
            at = @At("RETURN"), cancellable = true)
    private void nekoroftbchunkstweaks$saturateBiome(BiomeBlendMode blendMode, int[][] colors, int ax, int az,
                                                     CallbackInfoReturnable<Color4I> cir) {
        if (BlockColorTweaks.mode().saturated) {
            cir.setReturnValue(TextureColors.saturate(cir.getReturnValue()));
        }
    }
}
