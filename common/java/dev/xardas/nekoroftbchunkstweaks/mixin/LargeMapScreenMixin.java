package dev.xardas.nekoroftbchunkstweaks.mixin;

import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.xardas.nekoroftbchunkstweaks.Names;
import net.minecraft.client.resources.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The line under the large map shows the biome and block under the cursor through I18n.get, which
 * returns the raw key when a mod has no translation ("block.dtbop.jacaranda_leaves"). We show a
 * readable name instead. Cosmetic, so it is skipped quietly if FTB changes this code.
 */
@Mixin(LargeMapScreen.class)
public class LargeMapScreenMixin {

    @Redirect(method = "drawForeground", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/language/I18n;get(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String nekoroftbchunkstweaks$readableName(String key, Object[] args) {
        return Names.translate(key, args);
    }
}
