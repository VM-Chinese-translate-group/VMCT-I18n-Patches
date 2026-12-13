package top.vmct.i18npatches.theoneprobe.mixin;

import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.theoneprobe.HarvestLabels;

@Mixin(targets = "mcjty.theoneprobe.apiimpl.providers.HarvestInfoTools", remap = false)
abstract class HarvestInfoToolsMixin {
    // Translate the default label for each tag at display time and keep customized labels.
    @Redirect(
            method = {"getTools", "getLevels"},
            at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"),
            require = 2,
            allow = 2)
    private static Object vmct$harvestLabel(Map<?, ?> tags, Object tag) {
        Object configured = tags.get(tag);
        return configured instanceof String label ? HarvestLabels.translate(tag.toString(), label) : configured;
    }
}
