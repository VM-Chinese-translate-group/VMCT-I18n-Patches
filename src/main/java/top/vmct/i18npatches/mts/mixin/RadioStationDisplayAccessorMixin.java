package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.guis.components.GUIComponentTextBox;
import minecrafttransportsimulator.guis.instances.GUIRadio;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = GUIRadio.class, remap = false)
interface RadioStationDisplayAccessorMixin {
    @Accessor("stationDisplay")
    GUIComponentTextBox mtsI18n$getStationDisplay();
}
