package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.guis.instances.GUIConfig;
import minecrafttransportsimulator.mcinterface.IInterfaceInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIConfig.class, targets = "minecrafttransportsimulator.guis.instances.GUIConfig$13", remap = false)
public abstract class GuiMouseBindingMixin {
    @Redirect(method = {"setStates", "handleMouseClicked"}, at = @At(value = "INVOKE", target = "Lminecrafttransportsimulator/mcinterface/IInterfaceInput;getNameForMouseButton(I)Ljava/lang/String;"))
    private String localizeMouseBinding(IInterfaceInput input, int button) {
        return switch (button) {
            case 0 -> Texts.get("gui.controls.mouse_left");
            case 1 -> Texts.get("gui.controls.mouse_right");
            case 2 -> Texts.get("gui.controls.mouse_middle");
            default -> button > 2 ? Texts.get("gui.controls.mouse_numbered", button + 1) : input.getNameForMouseButton(button);
        };
    }
}
