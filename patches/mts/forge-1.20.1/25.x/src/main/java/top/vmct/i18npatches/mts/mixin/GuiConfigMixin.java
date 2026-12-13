package top.vmct.i18npatches.mts.mixin;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import minecrafttransportsimulator.baseclasses.ColorRGB;
import minecrafttransportsimulator.guis.components.AGUIComponent;
import minecrafttransportsimulator.guis.components.GUIComponentButton;
import minecrafttransportsimulator.guis.components.GUIComponentLabel;
import minecrafttransportsimulator.guis.instances.GUIConfig;
import minecrafttransportsimulator.jsondefs.JSONConfigEntry;
import minecrafttransportsimulator.systems.ConfigSystem;
import minecrafttransportsimulator.systems.LanguageSystem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.vmct.i18npatches.mts.ConfigScreenLayout;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIConfig.class, remap = false)
abstract class GuiConfigMixin implements ConfigScreenLayout.Owner {
    @Shadow private boolean configuringControls;
    @Shadow private boolean configuringRendering;
    @Shadow private GUIComponentButton renderConfigScreenButton;
    @Shadow private GUIComponentButton controlConfigScreenButton;
    @Shadow private GUIComponentButton controlScreenButton;
    @Shadow private GUIComponentButton renderMode0Button;
    @Shadow private GUIComponentButton renderMode1Button;
    @Shadow private GUIComponentButton renderMode2Button;
    @Shadow private GUIComponentButton soundVolumeUpButton;
    @Shadow private GUIComponentButton soundVolumeDownButton;
    @Shadow private GUIComponentButton radioVolumeUpButton;
    @Shadow private GUIComponentButton radioVolumeDownButton;
    @Shadow private GUIComponentButton finishKeyboardBindingsButton;
    @Shadow private GUIComponentLabel controlSelectionFaultLabel;
    @Shadow @Final private Map<GUIComponentButton, JSONConfigEntry<Integer>> renderNumberButtons;
    @Shadow @Final private Map<GUIComponentButton, String> controlSelectionButtons;

    @Unique private final ConfigScreenLayout mtsi18n$layout = new ConfigScreenLayout();

    @Override
    public ConfigScreenLayout vmctConfigLayout() {
        return mtsi18n$layout;
    }

    @Override
    public ConfigScreenLayout.Page vmctConfigPage() {
        if (configuringControls) return ConfigScreenLayout.Page.BINDINGS;
        return configuringRendering ? ConfigScreenLayout.Page.RENDERING : ConfigScreenLayout.Page.SETTINGS;
    }

    @Inject(method = "<init>()V", at = @At("RETURN"))
    private void mtsi18n$openRenderingPage(CallbackInfo callback) {
        configuringControls = false;
        configuringRendering = true;
    }

    @Inject(method = "setupComponents()V", at = @At("HEAD"))
    private void mtsi18n$resetLayout(CallbackInfo callback) {
        mtsi18n$layout.rebuild();
    }

    @Inject(method = "setupComponents()V", at = @At("RETURN"))
    private void mtsi18n$registerControls(CallbackInfo callback) {
        var sound = LanguageSystem.GUI_CONFIG_CONTROLS_SOUNDVOLUME.getCurrentValue().replaceFirst("[:：\\s]+$", "");
        var radio = LanguageSystem.GUI_CONFIG_CONTROLS_RADIOVOLUME.getCurrentValue().replaceFirst("[:：\\s]+$", "");
        var controls = ConfigSystem.client.controlSettings;
        mtsi18n$layout.setControls(List.of(renderConfigScreenButton, controlConfigScreenButton, controlScreenButton),
                List.of(renderMode0Button, renderMode1Button, renderMode2Button),
                List.of(new ConfigScreenLayout.Volume(sound, controls.soundVolume, soundVolumeDownButton, soundVolumeUpButton),
                        new ConfigScreenLayout.Volume(radio, controls.radioVolume, radioVolumeDownButton, radioVolumeUpButton)));
        var choices = ((GUIConfig) (Object) this).components.stream()
                .filter(controlSelectionButtons::containsKey)
                .map(GUIComponentButton.class::cast)
                .toList();
        for (GUIComponentButton choice : choices) {
            String category = controlSelectionButtons.get(choice);
            if (category.startsWith("airship.")) {
                choice.text = Texts.literal("gui.bindings." + category, choice.text);
            }
        }
        mtsi18n$layout.setBindings(choices, finishKeyboardBindingsButton, controlSelectionFaultLabel);
    }

    @Redirect(method = {"setupComponents()V", "setStates()V"},
            at = @At(value = "INVOKE", target = "Lminecrafttransportsimulator/systems/LanguageSystem$LanguageEntry;"
                    + "getCurrentValue()Ljava/lang/String;"))
    private String mtsi18n$localizeBindingAction(LanguageSystem.LanguageEntry entry) {
        String current = entry.getCurrentValue();
        if (entry.key != null && entry.key.startsWith("input.") && current.equals(entry.getDefaultValue())) {
            return Texts.literal(entry.key, current);
        }
        return current;
    }

    // Display full key names as supplied by the game so Page Up and Page Down remain distinct.
    @ModifyArg(method = "setupComponents()V",
            at = @At(value = "INVOKE", target = "Lminecrafttransportsimulator/guis/instances/GUIConfig$13;<init>("
                    + "Lminecrafttransportsimulator/guis/instances/GUIConfig;"
                    + "Lminecrafttransportsimulator/guis/components/AGUIBase;IIIILjava/lang/String;"
                    + "Lminecrafttransportsimulator/baseclasses/ColorRGB;I)V"), index = 8, require = 1, allow = 1)
    private int mtsi18n$keepFullBindingName(int originalLimit) {
        return Integer.MAX_VALUE;
    }

    @Redirect(method = "populateConfigButtonList(Ljava/util/Map;Ljava/lang/Object;I)V",
            at = @At(value = "NEW", target = "(IILminecrafttransportsimulator/baseclasses/ColorRGB;Ljava/lang/String;)"
                    + "Lminecrafttransportsimulator/guis/components/GUIComponentLabel;"), require = 2, allow = 2)
    private GUIComponentLabel mtsi18n$settingLabel(int x, int y, ColorRGB color, String fieldName) {
        return new GUIComponentLabel(x, y, color, Texts.literal("config." + fieldName.toLowerCase(Locale.ROOT), fieldName));
    }

    @Redirect(method = "populateConfigButtonList(Ljava/util/Map;Ljava/lang/Object;I)V",
            at = @At(value = "INVOKE", target = "Lminecrafttransportsimulator/guis/components/GUIComponentLabel;"
                    + "setComponent(Lminecrafttransportsimulator/guis/components/AGUIComponent;)Lminecrafttransportsimulator/guis/components/GUIComponentLabel;"),
            require = 2, allow = 2)
    private GUIComponentLabel mtsi18n$registerOption(GUIComponentLabel label, AGUIComponent component) {
        var button = (GUIComponentButton) component;
        mtsi18n$layout.addOption(label, button, renderNumberButtons.containsKey(button));
        return label.setComponent(button);
    }

    @Redirect(method = "setupComponents()V",
            at = @At(value = "INVOKE", target = "Lminecrafttransportsimulator/guis/components/GUIComponentLabel;"
                    + "setComponent(Lminecrafttransportsimulator/guis/components/AGUIComponent;)Lminecrafttransportsimulator/guis/components/GUIComponentLabel;"))
    private GUIComponentLabel mtsi18n$registerLabel(GUIComponentLabel label, AGUIComponent component) {
        mtsi18n$layout.linkLabel(label, component);
        if (component == renderMode1Button) mtsi18n$layout.setModeDescription(label);
        return label.setComponent(component);
    }
}
