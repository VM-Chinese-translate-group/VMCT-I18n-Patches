package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.entities.instances.PartGun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = PartGun.class, remap = false)
public abstract class PartGunAmmoMixin {
    @ModifyConstant(method = "getBulletText", constant = @Constant(stringValue = "EMPTY"))
    private String localizeEmptyAmmo(String text) {
        return Texts.get("overlay.ammo_empty");
    }

    @ModifyConstant(method = "getBulletText", constant = @Constant(stringValue = "X"))
    private String localizeAmmoCountSeparator(String text) {
        return Texts.get("overlay.ammo_count_separator");
    }
}
