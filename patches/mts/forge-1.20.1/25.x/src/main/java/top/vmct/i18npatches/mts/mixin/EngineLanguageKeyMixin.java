package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.systems.LanguageSystem;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(value = LanguageSystem.class, remap = false)
abstract class EngineLanguageKeyMixin {
    // Give the liquid-fuel tooltip its own key and retain the existing key for magic engines.
    @ModifyConstant(method = "<clinit>",
            slice = @Slice(
                    from = @At(value = "FIELD", opcode = Opcodes.PUTSTATIC, target =
                            "Lminecrafttransportsimulator/systems/LanguageSystem;ITEMINFO_ENGINE_FUELTYPE:"
                                    + "Lminecrafttransportsimulator/systems/LanguageSystem$LanguageEntry;"),
                    to = @At(value = "FIELD", opcode = Opcodes.PUTSTATIC, target =
                            "Lminecrafttransportsimulator/systems/LanguageSystem;ITEMINFO_ENGINE_FLUIDS:"
                                    + "Lminecrafttransportsimulator/systems/LanguageSystem$LanguageEntry;")),
            constant = @Constant(stringValue = "iteminfo.engine.fluids"), require = 1, allow = 1)
    private static String mtsi18n$separateLiquidFuelKey(String original) {
        return "iteminfo.engine.accepted_fluids";
    }
}
