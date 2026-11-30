package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.guis.instances.GUIPartBench;
import minecrafttransportsimulator.packloading.PackMaterialComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.KnownMessages;
import top.vmct.i18npatches.mts.MessageTemplate;

@Mixin(value = GUIPartBench.class, remap = false)
abstract class BenchMessageMixin {
    @Redirect(method = "updateNames", at = @At(value = "FIELD",
            target = "Lminecrafttransportsimulator/packloading/PackMaterialComponent;lastErrorMessage:Ljava/lang/String;",
            opcode = Opcodes.GETSTATIC))
    private String mtsi18n$materialError() {
        return MessageTemplate.translate(PackMaterialComponent.lastErrorMessage, KnownMessages.RECIPE);
    }
}
