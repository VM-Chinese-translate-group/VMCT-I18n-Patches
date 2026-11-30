package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.jsondefs.JSONConnectionGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "minecrafttransportsimulator.guis.instances.GUIPanel$SwitchEntry", remap = false)
public interface PanelConnectionAccessor {
    @Accessor("connectionDefiner")
    AEntityE_Interactable<?> mtsi18n$getDefiner();

    @Accessor("connectionGroup")
    JSONConnectionGroup mtsi18n$getGroup();
}
