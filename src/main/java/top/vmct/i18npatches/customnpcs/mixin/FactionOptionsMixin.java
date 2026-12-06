package top.vmct.i18npatches.customnpcs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.vmct.i18npatches.customnpcs.FactionNames;

@Mixin(targets = "noppes.npcs.controllers.data.FactionOptions", remap = false)
abstract class FactionOptionsMixin {
    @ModifyArg(method = "addPoints(Lnet/minecraft/world/entity/player/Player;Lnoppes/npcs/controllers/data/PlayerFactionData;IZI)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;m_237110_(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"),
            index = 1, require = 1, allow = 1)
    private Object[] vmct$translateFactionName(Object[] args) {
        return FactionNames.reputationArgs(args);
    }
}
