package top.vmct.i18npatches.mts.mixin;

import java.util.Arrays;
import java.util.stream.Collectors;

import minecrafttransportsimulator.packloading.JSONParser;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.vmct.i18npatches.mts.KnownMessages;
import top.vmct.i18npatches.mts.MessageTemplate;

@Mixin(value = JSONParser.class, remap = false)
abstract class PackEditorReportMixin {
    @Inject(method = {"exportAllJSONs", "importAllJSONs"}, at = @At("RETURN"), cancellable = true)
    private static void mtsi18n$report(CallbackInfoReturnable<String> callback) {
        String report = callback.getReturnValue();
        String translated = Arrays.stream(report.split("\n", -1))
                .map(line -> MessageTemplate.translate(line, KnownMessages.EDITOR))
                .collect(Collectors.joining("\n"));
        if (!report.equals(translated)) {
            callback.setReturnValue(translated);
        }
    }
}
