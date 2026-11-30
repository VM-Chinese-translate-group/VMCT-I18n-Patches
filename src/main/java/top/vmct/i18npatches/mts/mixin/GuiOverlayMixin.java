package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.guis.instances.GUIOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIOverlay.class, remap = false)
public abstract class GuiOverlayMixin {
    @ModifyConstant(method = "setStates", constant = @Constant(stringValue = "Gun:"))
    private String localizeHeldGun(String text) {
        return Texts.get("overlay.gun");
    }

    @ModifyConstant(method = "setStates", constant = @Constant(stringValue = " Loaded:"))
    private String localizeLoadedAmmo(String text) {
        return Texts.get("overlay.loaded");
    }

    @ModifyConstant(method = "setStates", constant = @Constant(stringValue = "Active Gun:"))
    private String localizeActiveGun(String text) {
        return Texts.get("overlay.active_gun");
    }

    @ModifyConstant(method = "setStates", constant = @Constant(stringValue = "None"))
    private String localizeMissingGun(String text) {
        return Texts.get("overlay.no_gun");
    }

    @Redirect(method = "setStates", at = @At(value = "INVOKE", target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"), require = 2)
    private String localizeTank(String format, Object[] arguments) {
        return switch (format) {
            case "%.1f/%.1fb" -> Texts.get("overlay.tank_empty", formatVolume(arguments[0]), formatVolume(arguments[1]));
            case "%s: %.1f/%.1fb" -> Texts.get("overlay.tank_fluid", arguments[0], formatVolume(arguments[1]), formatVolume(arguments[2]));
            default -> String.format(format, arguments);
        };
    }

    @Unique
    private static String formatVolume(Object value) {
        return String.format("%.1f", value);
    }
}
