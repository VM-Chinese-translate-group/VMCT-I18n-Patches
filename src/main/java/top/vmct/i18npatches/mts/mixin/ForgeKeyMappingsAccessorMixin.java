package top.vmct.i18npatches.mts.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "mcinterface1201.InterfaceInput", remap = false)
public interface ForgeKeyMappingsAccessorMixin {
    @Accessor("configKey")
    static KeyMapping mtsi18n$getConfigKey() {
        throw new AssertionError();
    }

    @Accessor("importKey")
    static KeyMapping mtsi18n$getImportKey() {
        throw new AssertionError();
    }
}
