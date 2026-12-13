package top.vmct.i18npatches.mts.mixin;

import java.util.Locale;

import minecrafttransportsimulator.systems.LanguageSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(targets = {
        "minecrafttransportsimulator.guis.instances.GUIConfig$29",
        "minecrafttransportsimulator.guis.instances.GUIConfig$30"
}, remap = false)
abstract class ConfigOptionTooltipMixin {
    @Redirect(method = "getTooltipText()Ljava/util/List;",
            at = @At(value = "INVOKE", target = "Lminecrafttransportsimulator/systems/LanguageSystem;"
                    + "getConfigSettingTooltip(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;"),
            require = 1, allow = 1)
    private String mtsi18n$tooltip(String fieldName, String comment) {
        return Texts.literal("config." + fieldName.toLowerCase(Locale.ROOT) + ".tooltip",
                LanguageSystem.getConfigSettingTooltip(fieldName, comment));
    }
}
