package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.guis.instances.GUIOverlay;
import minecrafttransportsimulator.jsondefs.JSONText;
import minecrafttransportsimulator.rendering.RenderText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIOverlay.class, remap = false)
abstract class PackOverlayTextMixin {
    @Redirect(method = "renderCustomElements(IIZF)V", at = @At(value = "INVOKE",
            target = "Lminecrafttransportsimulator/rendering/RenderText;drawGUIText(Ljava/lang/String;"
                    + "Lminecrafttransportsimulator/entities/components/AEntityD_Definable;"
                    + "Lminecrafttransportsimulator/jsondefs/JSONText;IIDF)V"))
    private void mtsi18n$drawLocalizedOverlay(String text, AEntityD_Definable<?> entity, JSONText definition,
                                             int width, int height, double depth, float alpha) {
        String value = text.equals(definition.defaultText) ? Texts.packLabel(entity.definition.packID, "overlay", text) : text;
        RenderText.drawGUIText(value, entity, definition, width, height, depth, alpha);
    }
}
