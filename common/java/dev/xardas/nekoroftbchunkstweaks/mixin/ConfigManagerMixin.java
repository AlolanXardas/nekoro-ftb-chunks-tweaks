package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.manager.ConfigManager;
import dev.ftb.mods.ftblibrary.snbt.config.SNBTConfig;
import dev.ftb.mods.ftblibrary.util.BooleanConsumer;
import dev.xardas.nekoroftbchunkstweaks.BlockColorTweaks;
import dev.xardas.nekoroftbchunkstweaks.TweaksConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Attaches our group to the FTB Chunks client config when FTB Chunks registers it (the file is
 * read only later, so our values load with the rest), and notices when the player saves it.
 */
@Mixin(value = ConfigManager.class, remap = false)
public class ConfigManagerMixin {

    @Inject(
        method = "registerClientConfig(Ldev/ftb/mods/ftblibrary/snbt/config/SNBTConfig;Ljava/lang/String;Ldev/ftb/mods/ftblibrary/util/BooleanConsumer;)Ldev/ftb/mods/ftblibrary/snbt/config/SNBTConfig;",
        at = @At("HEAD")
    )
    private void nekoroftbchunkstweaks$addGroup(SNBTConfig config, String groupPrefix, BooleanConsumer onEdited,
                                                CallbackInfoReturnable<SNBTConfig> cir) {
        TweaksConfig.onClientConfigRegistered(config);
    }

    @Inject(method = "editedOnClient(Ljava/lang/String;)V", at = @At("HEAD"))
    private void nekoroftbchunkstweaks$onEdited(String key, CallbackInfo ci) {
        if (TweaksConfig.FTB_CHUNKS_CLIENT_CONFIG.equals(key)) {
            BlockColorTweaks.onConfigChanged();
        }
    }
}
