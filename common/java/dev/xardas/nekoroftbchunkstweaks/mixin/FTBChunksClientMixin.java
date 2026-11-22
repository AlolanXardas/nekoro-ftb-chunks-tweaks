package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftbchunks.client.FTBChunksClient;
import dev.xardas.nekoroftbchunkstweaks.MapRescan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/** FTB starts its map here; chunks received before it are scanned again (MapRescan). */
@Mixin(value = FTBChunksClient.class, remap = false)
public class FTBChunksClientMixin {

    @Inject(method = "handlePlayerLogin(Ljava/util/UUID;)V", at = @At("TAIL"))
    private void nekoroftbchunkstweaks$rescan(UUID serverId, CallbackInfo ci) {
        MapRescan.request();
    }
}
