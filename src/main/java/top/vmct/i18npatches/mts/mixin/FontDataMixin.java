package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.baseclasses.ColorRGB;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.baseclasses.TransformationMatrix;
import minecrafttransportsimulator.rendering.RenderText;
import minecrafttransportsimulator.rendering.RenderText.TextAlignment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "minecrafttransportsimulator.rendering.RenderText$FontData", remap = false)
abstract class FontDataMixin {
    @Shadow @Final private float[] charWidths;
    @Shadow @Final private float[] charSpacings;
    @Shadow @Final private float charScale;

    // The last page contains full-width CJK punctuation and was excluded by integer division.
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 255), require = 1, allow = 1)
    private int mtsi18n$includeUnicodePageFf(int count) {
        return count + 1;
    }

    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 65535), require = 6, allow = 6)
    private int mtsi18n$includeLastCodeUnit(int count) {
        return count + 1;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void mtsi18n$separateCjkGlyphs(String fontName, CallbackInfo callback) {
        if (fontName != null) return;
        for (int glyph = 0x3400; glyph <= 0x9fff; ++glyph) {
            if (charWidths[glyph] > 0) charSpacings[glyph] = Math.max(0.5F, charSpacings[glyph]);
        }
    }

    @Inject(method = "getStringWidth", at = @At("HEAD"), cancellable = true)
    private void mtsi18n$measureLongestLine(String text, CallbackInfoReturnable<Float> callback) {
        if (text.indexOf('\n') < 0) return;
        float widest = 0;
        float line = 0;
        for (int i = 0; i < text.length(); ++i) {
            char glyph = text.charAt(i);
            if (glyph == RenderText.FORMATTING_CHAR && i + 1 < text.length()) {
                ++i;
            } else if (glyph == '\n') {
                widest = Math.max(widest, line);
                line = 0;
            } else {
                line += mtsi18n$advance(glyph);
            }
        }
        callback.setReturnValue(Math.max(widest, line));
    }

    @Inject(method = "renderText", at = @At("HEAD"), cancellable = true)
    private void mtsi18n$wrapUnspacedCjk(String text, TransformationMatrix transform, RotationMatrix rotation,
                                       TextAlignment alignment, float scale, boolean autoScale, int wrapWidth,
                                       boolean pixelCoords, ColorRGB color, boolean renderLit, int light, boolean onGui,
                                       float alpha, CallbackInfo callback) {
        if (!onGui || autoScale || scale <= 0 || wrapWidth <= 0 || text.indexOf(' ') >= 0
                || text.codePoints().noneMatch(codePoint -> Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN)) {
            return;
        }
        float limit = wrapWidth / (scale * charScale);
        StringBuilder wrapped = new StringBuilder(text.length());
        float line = 0;
        boolean changed = false;
        for (int i = 0; i < text.length(); ++i) {
            char glyph = text.charAt(i);
            if (glyph == RenderText.FORMATTING_CHAR && i + 1 < text.length()) {
                wrapped.append(glyph).append(text.charAt(++i));
                continue;
            }
            if (glyph == '\n') {
                line = 0;
            } else {
                float advance = mtsi18n$advance(glyph);
                if (line > 0 && line + advance > limit) {
                    wrapped.append('\n');
                    line = 0;
                    changed = true;
                }
                line += advance;
            }
            wrapped.append(glyph);
        }
        if (changed) {
            // The original no-space wrap branch advances its iterator without drawing the overflowing glyph.
            renderText(wrapped.toString(), transform, rotation, alignment, scale, false, 0,
                    pixelCoords, color, renderLit, light, onGui, alpha);
            callback.cancel();
        }
    }

    @Unique
    private float mtsi18n$advance(char glyph) {
        return charWidths[glyph] + (glyph == ' ' ? 1 : 2) * charSpacings[glyph];
    }

    @Shadow
    private void renderText(String text, TransformationMatrix transform, RotationMatrix rotation,
                            TextAlignment alignment, float scale, boolean autoScale, int wrapWidth, boolean pixelCoords,
                            ColorRGB color, boolean renderLit, int light, boolean onGui, float alpha) {
        throw new AssertionError();
    }
}
