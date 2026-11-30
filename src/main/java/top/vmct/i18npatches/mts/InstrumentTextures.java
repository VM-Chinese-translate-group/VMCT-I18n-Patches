package top.vmct.i18npatches.mts;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import top.vmct.i18npatches.VmctI18nPatches;

public final class InstrumentTextures {
    public record Label(String key, String english, int x, int y, int width, int height, int background, int color) {}
    public record Layout(String digest, List<Label> labels) {}

    private InstrumentTextures() {}

    // Localize labels on the installed atlas at load time and keep the original pixels elsewhere.
    public static NativeImage read(InputStream input, ResourceManager resources, ResourceLocation location) throws IOException {
        Layout layout = TextureSources.LAYOUTS.get(location.toString());
        if (layout == null) return NativeImage.m_85058_(input);

        String locale = Minecraft.m_91087_().m_91102_().m_264236_();
        Map<String, String> language = new HashMap<>();
        for (var resource : resources.m_213829_(new ResourceLocation(VmctI18nPatches.ID, "lang/" + locale + ".json"))) {
            try (InputStream translations = resource.m_215507_()) {
                Language.m_128108_(translations, language::put);
            } catch (IOException | RuntimeException e) {
                System.err.println("VMCT could not read instrument translations: " + e.getMessage());
            }
        }
        byte[] bytes = input.readAllBytes();
        try {
            bytes = localize(bytes, layout, language, page -> resources.m_215593_(
                    new ResourceLocation("mts", "textures/mcfont/unicode_page_%02x.png".formatted(page))).m_215507_());
        } catch (IOException | RuntimeException e) {
            System.err.println("VMCT could not localize " + location + ": " + e.getMessage());
        }
        return NativeImage.m_85058_(new ByteArrayInputStream(bytes));
    }

    @FunctionalInterface
    interface FontPages {
        InputStream open(int page) throws IOException;
    }

    static byte[] localize(byte[] bytes, Layout layout, Map<String, String> language, FontPages fonts) throws IOException {
        if (!digest(bytes).equals(layout.digest())) return bytes;
        Map<Integer, BufferedImage> pages = new HashMap<>();
        BufferedImage image = null;
        for (Label label : layout.labels()) {
            String translation = language.get(label.key());
            if (translation == null || translation.isBlank() || translation.equals(label.english())) continue;
            BufferedImage word = drawWord(translation, label.color(), pages, fonts);
            if (word == null) continue;
            if (image == null) image = ImageIO.read(new ByteArrayInputStream(bytes));
            var graphics = image.createGraphics();
            try {
                graphics.setComposite(AlphaComposite.Src);
                graphics.setColor(new Color(label.background(), true));
                graphics.fillRect(label.x(), label.y(), label.width(), label.height());
                graphics.setComposite(AlphaComposite.SrcOver);
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                float scale = Math.min((float) label.height() / word.getHeight(), (float) label.width() / word.getWidth());
                int width = Math.max(1, Math.round(word.getWidth() * scale));
                int height = Math.max(1, Math.round(word.getHeight() * scale));
                graphics.drawImage(word, label.x() + (label.width() - width) / 2,
                        label.y() + (label.height() - height) / 2, width, height, null);
            } finally {
                graphics.dispose();
            }
        }
        if (image == null) return bytes;
        var output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private static BufferedImage drawWord(String word, int color, Map<Integer, BufferedImage> pages, FontPages fonts)
            throws IOException {
        if (word.length() > 32 || word.codePoints().anyMatch(point -> point > 0xffff || Character.isISOControl(point))) return null;
        BufferedImage result = new BufferedImage(word.length() * 16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < word.length(); ++i) {
            int glyph = word.charAt(i);
            if (glyph == ' ') continue;
            int page = glyph >>> 8;
            BufferedImage font = pages.get(page);
            if (font == null) {
                try (InputStream input = fonts.open(page)) {
                    font = ImageIO.read(input);
                }
                pages.put(page, font);
            }
            int x = (glyph & 15) * 16;
            int y = ((glyph >>> 4) & 15) * 16;
            boolean visible = false;
            for (int dy = 0; dy < 16; ++dy) {
                for (int dx = 0; dx < 16; ++dx) {
                    int alpha = font.getRGB(x + dx, y + dy) & 0xff000000;
                    visible |= alpha != 0;
                    result.setRGB(i * 16 + dx, dy, alpha | (color & 0xffffff));
                }
            }
            if (!visible) return null;
        }
        return result;
    }

    private static String digest(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
