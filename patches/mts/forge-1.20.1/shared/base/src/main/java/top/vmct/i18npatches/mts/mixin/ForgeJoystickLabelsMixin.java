package top.vmct.i18npatches.mts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.vmct.i18npatches.mts.Texts;

@Mixin(targets = "mcinterface1201.InterfaceInput", remap = false)
abstract class ForgeJoystickLabelsMixin {
    @Inject(method = "getJoystickComponentName", at = @At("RETURN"), cancellable = true)
    private void mtsi18n$translateJoystickLabel(String joystickName, int index, CallbackInfoReturnable<String> callback) {
        String label = callback.getReturnValue();
        int separator = label.indexOf(": ");
        if (separator < 0) {
            return;
        }
        String key = switch (label.substring(0, separator)) {
            case "Axis" -> "forge.joystick.axis";
            case "Hat" -> "forge.joystick.hat";
            case "Button" -> "forge.joystick.button";
            default -> null;
        };
        if (key != null) {
            callback.setReturnValue(Texts.get(key, label.substring(separator + 2)));
        }
    }
}
