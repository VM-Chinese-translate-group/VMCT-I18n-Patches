package top.vmct.i18npatches.mts.mixin;

import mcinterface1201.WrapperPlayer;
import minecrafttransportsimulator.systems.LanguageSystem;
import minecrafttransportsimulator.systems.LanguageSystem.LanguageEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.KnownMessages;
import top.vmct.i18npatches.mts.MessageTemplate;

@Mixin(value = WrapperPlayer.class, remap = false)
abstract class DebugChatMixin {
    @Redirect(method = "displayChatMessage", at = @At(value = "INVOKE",
            target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String mtsi18n$debugMessage(String format, Object[] formatArgs, LanguageEntry language, Object[] messageArgs) {
        if (language == LanguageSystem.SYSTEM_DEBUG && formatArgs.length == 1 && formatArgs[0] instanceof String text) {
            return String.format(format, MessageTemplate.translate(text, KnownMessages.WARNING));
        }
        return String.format(format, formatArgs);
    }
}
