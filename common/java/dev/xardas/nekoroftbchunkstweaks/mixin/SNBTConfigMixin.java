package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.snbt.config.SNBTConfig;
import dev.xardas.nekoroftbchunkstweaks.TweaksConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps our options in the order they are added instead of sorted by name. */
@Mixin(value = SNBTConfig.class, remap = false)
public class SNBTConfigMixin {

    @Inject(method = "createClientConfig(Ldev/ftb/mods/ftblibrary/config/ConfigGroup;)V", at = @At("RETURN"))
    private void nekoroftbchunkstweaks$applyDisplayOrder(ConfigGroup group, CallbackInfo ci) {
        TweaksConfig.applyDisplayOrder((SNBTConfig) (Object) this, group);
    }
}
