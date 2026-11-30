package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.baseclasses.TransformationMatrix;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.rendering.RenderInstrument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.PackReadouts;

@Mixin(value = RenderInstrument.class, remap = false)
abstract class InstrumentReadoutMixin {
    @Redirect(method = "drawInstrument", at = @At(value = "INVOKE",
            target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"),
            require = 2, allow = 2)
    private static String mtsi18n$formatReadout(String format, Object[] values, AEntityE_Interactable<?> entity,
                                                TransformationMatrix transform, int index, boolean hud,
                                                boolean transparent, float partialTicks) {
        var definition = entity.instruments.get(index).definition;
        return PackReadouts.format(definition.packID, definition.systemName, format, values);
    }
}
