package top.vmct.i18npatches.customnpcs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import top.vmct.i18npatches.customnpcs.FactionNames;

@Pseudo
@Mixin(targets = "net.dochi.gameeditor.client.DialogueRuntimeScreen", remap = false)
abstract class DialogueRuntimeScreenMixin {
    @ModifyArg(method = "renderFactionNpcHoverContent(Lnet/minecraft/client/gui/GuiGraphics;II)V",
            slice = @Slice(from = @At(value = "INVOKE",
                    target = "Lnet/dochi/gameeditor/faction/FactionDialogueHoverInfo;factionName()Ljava/lang/String;")),
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/client/resources/language/I18n;m_118938_(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"),
            index = 1, require = 0, allow = 1)
    private Object[] vmct$translateFactionName(Object[] args) {
        args[0] = FactionNames.displayName((String) args[0]);
        return args;
    }
}
