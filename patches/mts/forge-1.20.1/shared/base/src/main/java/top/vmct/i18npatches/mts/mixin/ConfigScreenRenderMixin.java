package top.vmct.i18npatches.mts.mixin;

import mcinterface1201.BuilderGUI;
import mcinterface1201.InterfaceRender;
import minecrafttransportsimulator.guis.components.AGUIBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.vmct.i18npatches.mts.ConfigScreenLayout;

@Mixin(value = InterfaceRender.class, remap = false)
abstract class ConfigScreenRenderMixin {
    @Redirect(method = "renderGUI", at = @At(value = "INVOKE",
            target = "Lminecrafttransportsimulator/guis/components/AGUIBase;render(IIZF)V"), require = 2, allow = 2)
    private static void mtsi18n$renderGui(AGUIBase gui, int mouseX, int mouseY, boolean blending, float partialTick) {
        if (gui instanceof ConfigScreenLayout.Owner) {
            if (!blending) gui.setStates();
        } else {
            gui.render(mouseX, mouseY, blending, partialTick);
        }
    }

    @Inject(method = "renderGUI", at = @At("TAIL"))
    private static void mtsi18n$drawConfig(GuiGraphics graphics, int mouseX, int mouseY, int width, int height,
                                         float partialTick, boolean resized, CallbackInfo callback) {
        if (Minecraft.m_91087_().f_91080_ instanceof BuilderGUI screen && !screen.gui.components.isEmpty()
                && screen.gui instanceof ConfigScreenLayout.Owner config) {
            config.vmctConfigLayout().render(screen.gui, graphics, config.vmctConfigPage(), mouseX, mouseY);
        }
    }
}
