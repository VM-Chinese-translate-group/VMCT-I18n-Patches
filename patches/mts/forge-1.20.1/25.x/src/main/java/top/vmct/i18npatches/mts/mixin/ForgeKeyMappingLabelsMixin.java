package top.vmct.i18npatches.mts.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.MtsResources;

@Pseudo
@Mixin(targets = {
        "net.minecraft.client.gui.screens.controls.KeyBindsList",
        "com.blamejared.controlling.client.NewKeyBindsList",
        "com.gmail.rawlxxxviii.visual_keybinder.ui_list.DefaultKeyBindsList"
}, remap = false)
abstract class ForgeKeyMappingLabelsMixin {
    // Translate Controls labels while retaining the mapping names stored in options.txt.
    @Redirect(method = {"<init>", "lambda$buildEntries$1"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;m_90860_()Ljava/lang/String;"))
    private String mtsi18n$translateKeyMappingLabel(KeyMapping mapping) {
        return mtsi18n$getKeyMappingLabel(mapping);
    }

    @Redirect(method = "lambda$buildEntries$0", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;m_90860_()Ljava/lang/String;"), require = 0)
    private static String mtsi18n$translateKeyMappingSortLabel(KeyMapping mapping) {
        return mtsi18n$getKeyMappingLabel(mapping);
    }

    @ModifyArg(method = {"<init>", "lambda$buildEntries$1"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;m_237115_(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"),
            index = 0)
    private String mtsi18n$translateKeyMappingCategory(String category) {
        return "Immersive Vehicles (MTS)".equals(category)
                ? MtsResources.NAMESPACE + ".mts.forge.keys.category" : category;
    }

    @Unique
    private static String mtsi18n$getKeyMappingLabel(KeyMapping mapping) {
        if (mapping == ForgeKeyMappingsAccessorMixin.mtsi18n$getConfigKey()) {
            return MtsResources.NAMESPACE + ".mts.forge.keys.config";
        }
        if (mapping == ForgeKeyMappingsAccessorMixin.mtsi18n$getImportKey()) {
            return MtsResources.NAMESPACE + ".mts.forge.keys.import";
        }
        return mapping.m_90860_();
    }
}
