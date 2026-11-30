package top.vmct.i18npatches.mts.mixin;

import java.util.Locale;

import minecrafttransportsimulator.baseclasses.ColorRGB;
import minecrafttransportsimulator.guis.components.GUIComponentLabel;
import minecrafttransportsimulator.guis.instances.GUIConfig;
import minecrafttransportsimulator.rendering.RenderText.TextAlignment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIConfig.class, remap = false)
abstract class GuiConfigMixin {
    @Redirect(method = "populateConfigButtonList(Ljava/util/Map;Ljava/lang/Object;I)V",
            at = @At(value = "NEW", target = "(IILminecrafttransportsimulator/baseclasses/ColorRGB;Ljava/lang/String;)"
                    + "Lminecrafttransportsimulator/guis/components/GUIComponentLabel;"), require = 2, allow = 2)
    private GUIComponentLabel mtsi18n$settingLabel(int x, int y, ColorRGB color, String fieldName) {
        String label = Texts.literal("config." + fieldName.toLowerCase(Locale.ROOT), fieldName);
        return new GUIComponentLabel(x, y, color, label, TextAlignment.LEFT_ALIGNED, 1.0F, 72, null, true);
    }
}
