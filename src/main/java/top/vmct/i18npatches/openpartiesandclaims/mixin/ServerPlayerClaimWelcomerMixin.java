package top.vmct.i18npatches.openpartiesandclaims.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.openpartiesandclaims.Texts;
import xaero.pac.common.server.player.localization.AdaptiveLocalizer;

@Mixin(targets = "xaero.pac.common.server.claims.player.ServerPlayerClaimWelcomer", remap = false)
abstract class ServerPlayerClaimWelcomerMixin {
    // Keep the built-in wilderness name translatable on world join and border crossings.
    // Custom names pass through the original localizer, and the welcome message keeps its styles.
    @Redirect(method = "onPlayerTick", at = @At(value = "INVOKE",
            target = "Lxaero/pac/common/server/player/localization/AdaptiveLocalizer;getFor"
                    + "(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/Component;)"
                    + "Lnet/minecraft/network/chat/Component;"), require = 1, allow = 1)
    private Component vmct$localizeLocation(AdaptiveLocalizer localizer, ServerPlayer player, Component name) {
        Component localized = Texts.wildernessWelcomeName(name);
        return localized == name ? localizer.getFor(player, name) : localized;
    }

    @Redirect(method = "onPlayerTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;m_237110_"
                    + "(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"),
            require = 1, allow = 1)
    private MutableComponent vmct$formatWelcome(String key, Object[] arguments) {
        return Texts.claimWelcome(key, arguments);
    }
}
