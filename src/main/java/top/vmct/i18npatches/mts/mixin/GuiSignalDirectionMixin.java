package top.vmct.i18npatches.mts.mixin;

import java.util.Locale;
import minecrafttransportsimulator.blocks.components.ABlockBase.Axis;
import minecrafttransportsimulator.guis.instances.GUISignalController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUISignalController.class, targets = {
    "minecrafttransportsimulator.guis.instances.GUISignalController$6",
    "minecrafttransportsimulator.guis.instances.GUISignalController$GUIComponentIntersectionProperties"
}, remap = false)
public abstract class GuiSignalDirectionMixin {
    @Redirect(method = {"setupComponents", "onClicked", "<init>"}, at = @At(value = "INVOKE", target = "Lminecrafttransportsimulator/blocks/components/ABlockBase$Axis;name()Ljava/lang/String;"))
    private String localizeDirection(Axis axis) {
        return axis.xzPlanar ? Texts.get("gui.signal.direction." + axis.name().toLowerCase(Locale.ROOT)) : axis.name();
    }
}
