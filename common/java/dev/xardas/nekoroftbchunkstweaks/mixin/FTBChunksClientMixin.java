package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftbchunks.client.FTBChunksClient;
import dev.xardas.nekoroftbchunkstweaks.MapRescan;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * FTB starts its map here; chunks received before it are scanned again (MapRescan).
 * The minimap hides while the Tab player list is shown, like it does for F3, so it does not cover the list.
 */
@Mixin(value = FTBChunksClient.class, remap = false)
public class FTBChunksClientMixin {

    @Inject(method = "handlePlayerLogin(Ljava/util/UUID;)V", at = @At("TAIL"))
    private void nekoroftbchunkstweaks$rescan(UUID serverId, CallbackInfo ci) {
        MapRescan.request();
    }

    @Inject(method = "renderHud", at = @At("HEAD"), cancellable = true)
    private void nekoroftbchunkstweaks$hideForTab(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen == null && minecraft.options.keyPlayerList.isDown()) ci.cancel();
    }
}
