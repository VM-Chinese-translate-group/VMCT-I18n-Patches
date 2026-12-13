package top.vmct.i18npatches.customnpcs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import top.vmct.i18npatches.customnpcs.FactionNames;

@Pseudo
@Mixin(targets = "net.dochi.gameeditor.client.FactionOverviewScreen", remap = false)
abstract class FactionOverviewScreenMixin {
    private static final String ENTRY_NAME = "Lnet/dochi/gameeditor/faction/FactionOverviewSnapshot$Entry;factionName()Ljava/lang/String;";
    private static final String LOCALIZED = "Lnet/dochi/gameeditor/client/FactionOverviewScreen;localized(Ljava/lang/String;)Ljava/lang/String;";
    private static final String LIST = "renderFactionList(Lnet/minecraft/client/gui/GuiGraphics;Lnet/dochi/gameeditor/hud/CompiledLayoutElement;"
            + "Lnet/dochi/gameeditor/layout/LayoutRuntimeRenderer$RuntimeRect;II)V";

    @ModifyArg(method = {
            "renderElementForComponentTile(Lnet/minecraft/client/gui/GuiGraphics;Lnet/dochi/gameeditor/hud/CompiledLayoutElement;"
                    + "Lnet/dochi/gameeditor/layout/LayoutRuntimeRenderer$RuntimeRect;II)V",
            "renderIcon(Lnet/minecraft/client/gui/GuiGraphics;Lnet/dochi/gameeditor/faction/FactionOverviewSnapshot$Entry;IIII)V",
            "filteredEntries()Ljava/util/List;",
            LIST
    }, slice = @Slice(from = @At(value = "INVOKE", target = ENTRY_NAME, ordinal = 0)),
            at = @At(value = "INVOKE", target = LOCALIZED, ordinal = 0), index = 0, require = 0)
    private String vmct$translateFactionName(String original) {
        return FactionNames.displayName(original);
    }

    @ModifyArg(method = LIST, slice = @Slice(from = @At(value = "INVOKE", target = ENTRY_NAME, ordinal = 1)),
            at = @At(value = "INVOKE", target = LOCALIZED, ordinal = 0), index = 0, require = 0, allow = 1)
    private String vmct$translateSecondFactionListLabel(String original) {
        return FactionNames.displayName(original);
    }
}
