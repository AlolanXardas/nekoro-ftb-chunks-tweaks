package dev.xardas.nekoroftbchunkstweaks.mixin;

import com.google.gson.JsonObject;
import dev.ftb.mods.ftbchunks.ColorMapLoader;
import dev.ftb.mods.ftbchunks.client.map.color.BlockColor;
import dev.xardas.nekoroftbchunkstweaks.BlockColorTweaks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Learns which blocks have a color in some ftbchunks_block_colors.json, and passes every color
 * FTB Chunks hands out through BlockColorTweaks. FTB's own table stays untouched.
 */
@Mixin(ColorMapLoader.class)
public class ColorMapLoaderMixin {

    @Inject(method = "apply(Lcom/google/gson/JsonObject;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("TAIL"))
    private void nekoroftbchunkstweaks$loaded(JsonObject object, ResourceManager resourceManager, ProfilerFiller profiler,
                                              CallbackInfo ci) {
        BlockColorTweaks.onColorMapLoaded(object.keySet());
    }

    @Inject(method = "getBlockColor(Lnet/minecraft/resources/ResourceLocation;)Ldev/ftb/mods/ftbchunks/client/map/color/BlockColor;",
            at = @At("RETURN"), cancellable = true)
    private static void nekoroftbchunkstweaks$adjust(ResourceLocation id, CallbackInfoReturnable<BlockColor> cir) {
        cir.setReturnValue(BlockColorTweaks.adjust(id, cir.getReturnValue()));
    }
}
