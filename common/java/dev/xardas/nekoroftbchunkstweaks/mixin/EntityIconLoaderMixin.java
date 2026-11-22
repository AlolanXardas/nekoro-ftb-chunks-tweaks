package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftblibrary.icon.EntityIconLoader;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.xardas.nekoroftbchunkstweaks.MobIcons;
import dev.xardas.nekoroftbchunkstweaks.TweaksConfig;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FTB Library falls back to two generic dots (NORMAL, HOSTILE) for mobs without a face icon; those
 * get a picture of the mob instead. Mobs with a face icon, and icons other mods return earlier
 * (e.g. Pokemon from Nekoro FTB Chunks Cobblemon Icons), are not touched.
 */
@Mixin(EntityIconLoader.class)
public class EntityIconLoaderMixin {

    @Inject(method = "getIcon(Lnet/minecraft/world/entity/Entity;)Ldev/ftb/mods/ftblibrary/icon/Icon;",
            at = @At("RETURN"), cancellable = true)
    private static void nekoroftbchunkstweaks$mobIcon(Entity entity, CallbackInfoReturnable<Icon> cir) {
        Icon icon = cir.getReturnValue();
        // Only FTB's fallback dots: icons from FTB, FTB Chunks - Modded Support or resource packs always win.
        if (TweaksConfig.mobIcons() && (icon == EntityIconLoader.NORMAL || icon == EntityIconLoader.HOSTILE)) {
            Icon mob = MobIcons.get(entity);
            if (mob != null) {
                cir.setReturnValue(mob);
            }
        }
    }
}
