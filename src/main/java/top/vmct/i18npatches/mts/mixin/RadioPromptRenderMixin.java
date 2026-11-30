package top.vmct.i18npatches.mts.mixin;

import minecrafttransportsimulator.guis.components.AGUIBase;
import minecrafttransportsimulator.guis.components.GUIComponentTextBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIComponentTextBox.class, remap = false)
abstract class RadioPromptRenderMixin {
    @Unique
    private static final String mtsI18n$TEACH_PROMPT =
        "Type or paste a URL (CTRL+V).\nThen press press a preset button.";

    @ModifyArg(
        method = "renderText(ZI)V",
        at = @At(
            value = "INVOKE",
            target = "Lminecrafttransportsimulator/rendering/RenderText;drawText("
                + "Ljava/lang/String;Ljava/lang/String;Lminecrafttransportsimulator/baseclasses/Point3D;"
                + "Lminecrafttransportsimulator/baseclasses/ColorRGB;"
                + "Lminecrafttransportsimulator/rendering/RenderText$TextAlignment;FZIZI)V"
        ),
        index = 0,
        require = 3,
        allow = 3
    )
    private String mtsI18n$renderRadioPrompt(String text) {
        boolean blinking = (mtsI18n$TEACH_PROMPT + "_").equals(text);
        if (!blinking && !mtsI18n$TEACH_PROMPT.equals(text)) {
            return text;
        }

        if (AGUIBase.activeInputGUI instanceof RadioStationDisplayAccessorMixin radio
            && radio.mtsI18n$getStationDisplay() == (Object) this
            && mtsI18n$TEACH_PROMPT.equals(((GUIComponentTextBox) (Object) this).getText())) {
            // The preset save action reads the textbox contents as a URL.
            String translated = Texts.get("radio.url_prompt");
            return blinking ? translated + "_" : translated;
        }
        return text;
    }
}
