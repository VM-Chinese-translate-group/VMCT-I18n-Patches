package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.guis.components.GUIComponentButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIComponentButton.class, remap = false)
abstract class ConfigToggleRenderMixin {
    // The toggle click handler parses the stored boolean. Translate only the draw argument.
    @ModifyArg(method = "renderText(ZI)V",
            at = @At(value = "INVOKE", target = "Lminecrafttransportsimulator/rendering/RenderText;"
                    + "drawText(Ljava/lang/String;Ljava/lang/String;Lminecrafttransportsimulator/baseclasses/Point3D;"
                    + "Lminecrafttransportsimulator/baseclasses/ColorRGB;"
                    + "Lminecrafttransportsimulator/rendering/RenderText$TextAlignment;FZIZI)V"), index = 0)
    private String mtsi18n$toggleLabel(String text) {
        if (getClass().getName().equals("minecrafttransportsimulator.guis.instances.GUIConfig$30")) {
            return Texts.literal("config.value." + text, text);
        }
        return text;
    }
}
