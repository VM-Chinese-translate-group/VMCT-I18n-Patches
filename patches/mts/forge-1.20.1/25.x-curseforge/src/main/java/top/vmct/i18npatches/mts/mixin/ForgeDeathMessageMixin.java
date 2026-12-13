package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.systems.LanguageSystem.LanguageEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.vmct.i18npatches.mts.MtsResources;

@Mixin(targets = "mcinterface1201.WrapperEntity$IVDamageSource", remap = false)
abstract class ForgeDeathMessageMixin {
    @Shadow @Final private Damage damage;

    @Inject(method = "m_6157_(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/network/chat/Component;", at = @At("HEAD"), cancellable = true)
    private void mtsi18n$translateDeathMessage(LivingEntity victim, CallbackInfoReturnable<Component> callback) {
        LanguageEntry entry = damage.language;
        if (entry == null || entry.key == null || !mtsi18n$isBuiltInDeath(entry.key)) {
            return;
        }
        Entity attacker = ((DamageSource) (Object) this).m_7639_();
        String key = MtsResources.NAMESPACE + ".mts." + entry.key;
        String fallback = entry.getDefaultValue();
        callback.setReturnValue(attacker == null
                ? Component.m_264642_(key, fallback, victim.m_5446_())
                : Component.m_264642_(key, fallback, victim.m_5446_(), attacker.m_5446_()));
    }

    @Unique
    private static boolean mtsi18n$isBuiltInDeath(String key) {
        return switch (key) {
            case "death.bullet.null", "death.bullet.player",
                 "death.explosion.null", "death.explosion.player",
                 "death.propeller.null", "death.propeller.player",
                 "death.jet_intake.null", "death.jet_intake.player",
                 "death.jet_exhaust.null", "death.jet_exhaust.player",
                 "death.wheel.null", "death.wheel.player",
                 "death.crash.null", "death.crash.player",
                 "death.hitbox.null", "death.hitbox.player" -> true;
            default -> false;
        };
    }
}
