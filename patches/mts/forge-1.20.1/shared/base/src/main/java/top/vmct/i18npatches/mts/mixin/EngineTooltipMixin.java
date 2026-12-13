package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.items.instances.ItemPartEngine;
import minecrafttransportsimulator.jsondefs.JSONPart.JSONPartEngine;
import minecrafttransportsimulator.systems.LanguageSystem.LanguageEntry;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = ItemPartEngine.class, remap = false)
abstract class EngineTooltipMixin {
    // Translate the displayed fuel type while keeping its ID available to the fuel configuration.
    @Redirect(method = "addTooltipLines",
            slice = @Slice(
                    from = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target =
                            "Lminecrafttransportsimulator/systems/LanguageSystem;ITEMINFO_ENGINE_FUELTYPE:"
                                    + "Lminecrafttransportsimulator/systems/LanguageSystem$LanguageEntry;"),
                    to = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target =
                            "Lminecrafttransportsimulator/systems/LanguageSystem;ITEMINFO_ENGINE_MAGIC:"
                                    + "Lminecrafttransportsimulator/systems/LanguageSystem$LanguageEntry;")),
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target =
                    "Lminecrafttransportsimulator/jsondefs/JSONPart$JSONPartEngine;fuelType:Ljava/lang/String;"),
            require = 1, allow = 1)
    private String mtsi18n$showLocalizedFuelType(JSONPartEngine engine) {
        return Texts.literal("tooltip.engine.fuel_type." + engine.fuelType, engine.fuelType);
    }

    @Redirect(method = "addTooltipLines",
            slice = @Slice(
                    from = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target =
                            "Lminecrafttransportsimulator/systems/LanguageSystem;ITEMINFO_ENGINE_FLUIDS:"
                                    + "Lminecrafttransportsimulator/systems/LanguageSystem$LanguageEntry;"),
                    to = @At(value = "INVOKE", target = "Ljava/lang/StringBuilder;substring(II)Ljava/lang/String;")),
            at = @At(value = "INVOKE", target =
                    "Lminecrafttransportsimulator/systems/LanguageSystem$LanguageEntry;getCurrentValue()Ljava/lang/String;"),
            require = 1, allow = 1)
    private String mtsi18n$showLocalizedLiquidFuelLabel(LanguageEntry label) {
        String value = label.getCurrentValue();
        return value.equals(label.getDefaultValue()) ? Texts.literal("tooltip.engine.accepted_fluids", value) : value;
    }

    @Redirect(method = "addTooltipLines",
            at = @At(value = "INVOKE", target = "Ljava/lang/StringBuilder;substring(II)Ljava/lang/String;"),
            require = 1, allow = 1)
    private String mtsi18n$preserveEmptyLiquidFuelLabel(StringBuilder line, int start, int end) {
        if (end >= start && line.charAt(end) == ',' && line.charAt(end + 1) == ' ') {
            return line.substring(start, end);
        }
        return line.toString().stripTrailing();
    }
}
