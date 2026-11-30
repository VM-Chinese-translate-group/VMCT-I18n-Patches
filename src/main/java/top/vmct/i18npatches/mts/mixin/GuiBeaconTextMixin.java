package top.vmct.i18npatches.mts.mixin;

import java.util.Map;
import minecrafttransportsimulator.baseclasses.ColorRGB;
import minecrafttransportsimulator.blocks.tileentities.instances.TileEntityBeacon;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.guis.components.GUIComponentLabel;
import minecrafttransportsimulator.guis.instances.GUITextEditor;
import minecrafttransportsimulator.jsondefs.JSONText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUITextEditor.class, remap = false)
public abstract class GuiBeaconTextMixin {
    @Redirect(
        method = "addSingleTextEntry",
        at = @At(value = "NEW", target = "(IILminecrafttransportsimulator/baseclasses/ColorRGB;Ljava/lang/String;)Lminecrafttransportsimulator/guis/components/GUIComponentLabel;")
    )
    private GUIComponentLabel localizeBeaconLabel(
        int x, int y, ColorRGB color, String fieldName, AEntityD_Definable<?> entity, Map.Entry<JSONText, String> entry
    ) {
        if (entity instanceof TileEntityBeacon) {
            // Beacon field names remain unchanged in saves and text-edit packets.
            fieldName = switch (fieldName) {
                case TileEntityBeacon.BEACON_NAME_TEXT_KEY -> Texts.get("gui.beacon.name");
                case TileEntityBeacon.BEACON_GLIDESLOPE_TEXT_KEY -> Texts.get("gui.beacon.glide_slope");
                case TileEntityBeacon.BEACON_BEARING_TEXT_KEY -> Texts.get("gui.beacon.bearing");
                default -> fieldName;
            };
        } else {
            fieldName = Texts.packLabel(entity.definition.packID, "field", fieldName);
        }
        return new GUIComponentLabel(x, y, color, fieldName);
    }
}
