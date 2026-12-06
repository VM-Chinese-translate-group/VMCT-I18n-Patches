package top.vmct.i18npatches.mts.mixin;

import mcinterface1201.BuilderGUI;
import minecrafttransportsimulator.guis.components.AGUIBase;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.vmct.i18npatches.mts.ConfigScreenLayout;

@Mixin(value = BuilderGUI.class, remap = false)
abstract class ConfigScreenInputMixin extends Screen {
    @Shadow @Final public AGUIBase gui;

    protected ConfigScreenInputMixin(Component title) {
        super(title);
    }

    @Inject(method = "m_6375_(DDI)Z", at = @At("HEAD"), cancellable = true)
    private void mtsi18n$clickConfig(double x, double y, int mouseButton, CallbackInfoReturnable<Boolean> callback) {
        if (gui instanceof ConfigScreenLayout.Owner config) {
            boolean handled = config.vmctConfigLayout().click(gui, x, y, mouseButton);
            if (handled) {
                f_96541_.m_91106_().m_120367_(SimpleSoundInstance.m_263171_(SoundEvents.f_12490_, 1.0F));
            }
            callback.setReturnValue(handled);
        }
    }

    @Override
    public boolean m_6050_(double x, double y, double delta) {
        if (gui instanceof ConfigScreenLayout.Owner config
                && config.vmctConfigLayout().scroll(x, y, delta)) return true;
        return super.m_6050_(x, y, delta);
    }
}
