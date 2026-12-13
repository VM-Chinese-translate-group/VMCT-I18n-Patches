package top.vmct.i18npatches.mts;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class MtsMixinPlugin implements IMixinConfigPlugin {
    @Override
    public List<String> getMixins() {
        LoadingModList loading = LoadingModList.get();
        if (loading == null || loading.getMods().stream().noneMatch(mod ->
                "mts".equals(mod.getModId()) && MtsModule.VERSIONS.contains(mod.getVersion().toString()))) {
            return List.of();
        }
        List<String> mixins = new ArrayList<>(MtsModule.COMMON);
        if (FMLEnvironment.dist.isClient()) {
            mixins.addAll(MtsModule.CLIENT);
        }
        return mixins;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> ownTargets, Set<String> otherTargets) {
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
