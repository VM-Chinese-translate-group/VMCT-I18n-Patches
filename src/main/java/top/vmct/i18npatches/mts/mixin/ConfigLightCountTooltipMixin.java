package top.vmct.i18npatches.mts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.vmct.i18npatches.mts.Texts;

@Mixin(targets = "minecrafttransportsimulator.guis.instances.GUIConfig$29", remap = false)
abstract class ConfigLightCountTooltipMixin {
    @ModifyArg(method = "getTooltipText()Ljava/util/List;",
            at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"), index = 0)
    private Object mtsi18n$tooltip(Object comment) {
        return Texts.literal("config.dynl_maxlights.tooltip", (String) comment);
    }
}
