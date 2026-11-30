package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.guis.instances.GUIHUD;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIHUD.class, remap = false)
public abstract class GuiHudMixin {
    @Redirect(method = "setStates", at = @At(value = "INVOKE", target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String localizeHealth(String format, Object[] arguments) {
        return "Health: %d/%d".equals(format) ? Texts.get("hud.health", arguments) : String.format(format, arguments);
    }
}
