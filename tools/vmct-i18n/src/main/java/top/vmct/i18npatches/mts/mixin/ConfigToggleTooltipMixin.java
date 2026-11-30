package top.vmct.i18npatches.mts.mixin;

import java.util.Locale;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.vmct.i18npatches.mts.Texts;

@Mixin(targets = "minecrafttransportsimulator.guis.instances.GUIConfig$30", remap = false)
abstract class ConfigToggleTooltipMixin {
    @Shadow @Final private String val$fieldName;

    @ModifyArg(method = "getTooltipText()Ljava/util/List;",
            at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"), index = 0)
    private Object mtsi18n$tooltip(Object comment) {
        return Texts.literal("config." + val$fieldName.toLowerCase(Locale.ROOT) + ".tooltip", (String) comment);
    }
}
