package top.vmct.i18npatches.mts.mixin;

import java.util.List;
import java.util.Map;
import minecrafttransportsimulator.baseclasses.ColorRGB;
import minecrafttransportsimulator.baseclasses.ComputedVariable;
import minecrafttransportsimulator.guis.components.AGUIBase;
import minecrafttransportsimulator.guis.components.GUIComponentLabel;
import minecrafttransportsimulator.guis.instances.GUIPanel;
import minecrafttransportsimulator.jsondefs.JSONConnectionGroup;
import minecrafttransportsimulator.jsondefs.JSONPanel;
import minecrafttransportsimulator.rendering.RenderText.TextAlignment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIPanel.class, remap = false)
abstract class PanelLabelsMixin extends AGUIBase {
    @Shadow @Final private JSONPanel definition;
    @Shadow @Final private List<?> trailerSwitchDefs;

    // Localize the displayed names while the vehicle continues to use its original control identifiers.
    @Redirect(method = "setupComponents()V", at = @At(value = "INVOKE",
            target = "Ljava/util/Map$Entry;getKey()Ljava/lang/Object;"), require = 1, allow = 1)
    private Object mtsi18n$localizeCustomControl(Map.Entry<String, List<ComputedVariable>> entry) {
        String original = entry.getKey();
        for (ComputedVariable variable : entry.getValue()) {
            if (variable.entity == null) continue;
            String localized = Texts.packLabel(variable.entity.definition.packID, "control", original);
            if (!localized.equals(original)) return localized;
        }
        return original;
    }

    @Redirect(method = "setupComponents()V", at = @At(value = "FIELD",
            target = "Lminecrafttransportsimulator/jsondefs/JSONConnectionGroup;groupName:Ljava/lang/String;"),
            require = 1, allow = 1)
    private String mtsi18n$localizeConnection(JSONConnectionGroup group) {
        if (group.groupName == null) return null;
        for (Object value : trailerSwitchDefs) {
            PanelConnectionAccessor entry = (PanelConnectionAccessor) value;
            if (entry.mtsi18n$getGroup() == group) {
                return Texts.packLabel(entry.mtsi18n$getDefiner().definition.packID, "connection", group.groupName);
            }
        }
        return group.groupName;
    }

    @Redirect(method = "setupComponents()V",
            at = @At(value = "NEW", target = "(IILminecrafttransportsimulator/baseclasses/ColorRGB;Ljava/lang/String;"
                    + "Lminecrafttransportsimulator/rendering/RenderText$TextAlignment;F)"
                    + "Lminecrafttransportsimulator/guis/components/GUIComponentLabel;"), require = 1, allow = 1)
    private GUIComponentLabel mtsi18n$panelLabel(int x, int y, ColorRGB color, String original,
                                                TextAlignment alignment, float scale) {
        String text = mtsi18n$localizePanelLabel(original);
        if (text.codePoints().noneMatch(codePoint -> Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN)) {
            return new GUIComponentLabel(x, y, color, text, alignment, scale);
        }
        int left = x - (guiLeft + 3);
        int right = guiLeft + getWidth() - 3 - x;
        for (var component : definition.panel.components) {
            int baseline = guiTop + (int) component.pos.y + component.height + 1;
            if (Math.abs(baseline - y) >= 8) continue;
            int distance = guiLeft + (int) component.pos.x + component.width / 2 - x;
            if (distance < 0) left = Math.min(left, -distance / 2 - 1);
            if (distance > 0) right = Math.min(right, distance / 2 - 1);
        }
        int width = Math.max(14, 2 * Math.min(left, right));
        return new GUIComponentLabel(x, y, color, text, alignment, scale, width, null, true);
    }

    @Unique
    private String mtsi18n$localizePanelLabel(String text) {
        String key = switch (definition.packID + ":" + definition.systemName + ":" + text) {
            case "mts:default_plane:AUTO" -> "panel.autopilot";
            case "mts:default_plane:REV" -> "panel.reverse_thrust_short";
            case "mts:default_plane:GEAR" -> "panel.landing_gear";
            case "mts:default_car:CRUISE" -> "panel.cruise";
            case "mts:default_car:REVERSE" -> "panel.reverse_thrust";
            default -> null;
        };
        return key == null ? Texts.packLabel(definition.packID, "panel." + definition.systemName, text)
                : Texts.literal(key, text);
    }
}
