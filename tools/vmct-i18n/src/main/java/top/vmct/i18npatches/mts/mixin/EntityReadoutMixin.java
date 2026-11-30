package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.PackReadouts;

@Mixin(value = AEntityD_Definable.class, remap = false)
abstract class EntityReadoutMixin {
    @Redirect(method = "formatTextValue", at = @At(value = "INVOKE",
            target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"),
            require = 2, allow = 2)
    private String mtsi18n$formatReadout(String format, Object[] values) {
        var definition = ((AEntityD_Definable<?>) (Object) this).definition;
        return PackReadouts.format(definition.packID, definition.systemName, format, values);
    }
}
