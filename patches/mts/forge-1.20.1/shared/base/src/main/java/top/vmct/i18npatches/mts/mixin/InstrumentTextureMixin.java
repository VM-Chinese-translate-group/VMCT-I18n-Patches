package top.vmct.i18npatches.mts.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.InstrumentTextures;

@Mixin(targets = "net.minecraft.client.renderer.texture.SimpleTexture$TextureImage", remap = false)
abstract class InstrumentTextureMixin {
    @Redirect(method = "m_118155_", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/NativeImage;m_85058_(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;"))
    private static NativeImage mtsi18n$readLocalizedInstrument(InputStream input, ResourceManager resources,
                                                              ResourceLocation location) throws IOException {
        return InstrumentTextures.read(input, resources, location);
    }
}
