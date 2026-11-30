package top.vmct.i18npatches.mts.mixin;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import minecrafttransportsimulator.entities.instances.EntityRadio;
import minecrafttransportsimulator.guis.instances.GUIRadio;
import minecrafttransportsimulator.sound.RadioStation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.vmct.i18npatches.mts.Texts;

@Mixin(value = GUIRadio.class, remap = false)
abstract class RadioDisplayMixin {
    @Unique
    private static final Pattern mtsI18n$LOCAL_INFO =
        Pattern.compile("Station: (.*?)\\nNow Playing: (.*?)\\nBuffers:(X*)", Pattern.DOTALL);

    @Unique
    private static final Pattern mtsI18n$STREAM_INFO =
        Pattern.compile("Name: (.*?)\\nDesc: (.*?)\\nGenre: (.*?)\\nBuffers:(X*)", Pattern.DOTALL);

    @Unique
    private static final Pattern mtsI18n$DYNAMIC_STATUS = Pattern.compile(
        "(?:Fewer than ([0-9]+) folders in mts_music\\.\\nGo add some!"
            + "|CONNECTING - TRY #([0-9]+)|BUFFERING - TRY #([0-9]+)"
            + "|ERROR: Unsupported audio format of (.+)\\.  Contact the mod author\\."
            + "|ERROR: Format (.+) is NOT an audio format\\.  Is this really a music URL\\?)");

    @Redirect(
        method = {"setupComponents", "setStates"},
        at = @At(value = "FIELD", target = "Lminecrafttransportsimulator/entities/instances/EntityRadio;displayText:Ljava/lang/String;"),
        require = 2,
        allow = 2
    )
    private String mtsI18n$radioStatus(EntityRadio radio) {
        String text = radio.displayText;
        if (text == null) {
            return null;
        }

        return switch (text) {
            case "Radio turned off." -> Texts.get("radio.status.off");
            case "Ready to play from files on your PC.\nPress a station number to start.\nFiles are in folders in the mts_music directory." ->
                Texts.get("radio.status.local_ready");
            case "Ready to play from files on the server.\nPress a station number to start." ->
                Texts.get("radio.status.server_ready");
            case "Ready to play from internet streams.\nPress a station number to start.\nOr press SET to set a station URL." ->
                Texts.get("radio.status.internet_ready");
            case "This method of playback is not supported .... yet!" -> Texts.get("radio.status.unsupported_playback");
            default -> text;
        };
    }

    @Redirect(
        method = "setStates",
        at = @At(value = "FIELD", target = "Lminecrafttransportsimulator/sound/RadioStation;displayText:Ljava/lang/String;"),
        allow = 1
    )
    private String mtsI18n$stationStatus(RadioStation station) {
        String text = station.displayText;
        if (text == null || text.isEmpty()) {
            return text;
        }

        // Translate the display copy after the radio has processed its original buffer marker.
        if (text.startsWith("Station: ")) {
            Matcher info = mtsI18n$LOCAL_INFO.matcher(text);
            return info.matches() ? Texts.get("radio.status.local_info", info.group(1), info.group(2), info.group(3)) : text;
        }
        if (text.startsWith("Name: ")) {
            Matcher info = mtsI18n$STREAM_INFO.matcher(text);
            return info.matches() ? Texts.get("radio.status.stream_info", info.group(1), info.group(2), info.group(3), info.group(4)) : text;
        }

        return switch (text) {
            case "No station set for this preset.  Press SET to teach a station." -> Texts.get("radio.status.no_station");
            case "CONNECTING" -> Texts.get("radio.status.connecting");
            case "ERROR: No content-type header found.  Contact the mod author for more information." ->
                Texts.get("radio.error.missing_content_type");
            case "ERROR: WAV file format not supported...yet.  Contact the mod author." -> Texts.get("radio.error.wav");
            case "ERROR: Who the heck streams in FLAC?  Contact the mod author." -> Texts.get("radio.error.flac");
            case "ERROR: Unable to open URL.  Have you tried playing it in another application first?" ->
                Texts.get("radio.error.open_url");
            case "ERROR: Was able to connect to URL but not open stream.  Try again later?" ->
                Texts.get("radio.error.open_stream");
            case "DISPLAY MALFUNCTION!\nTURN RADIO OFF AND ON TO RESET!" -> Texts.get("radio.error.display");
            default -> mtsI18n$dynamicStationStatus(text);
        };
    }

    @Unique
    private static String mtsI18n$dynamicStationStatus(String text) {
        Matcher status = mtsI18n$DYNAMIC_STATUS.matcher(text);
        if (!status.matches()) {
            return text;
        }

        if (status.group(1) != null) {
            return Texts.get("radio.status.fewer_folders", status.group(1));
        }
        if (status.group(2) != null) {
            return Texts.get("radio.status.connecting_attempt", status.group(2));
        }
        if (status.group(3) != null) {
            return Texts.get("radio.status.buffering_attempt", status.group(3));
        }
        if (status.group(4) != null) {
            return Texts.get("radio.error.unsupported_audio", status.group(4));
        }
        return Texts.get("radio.error.not_audio", status.group(5));
    }

    @ModifyArg(
        method = "presetButtonClicked",
        at = @At(value = "INVOKE", target = "Lminecrafttransportsimulator/guis/components/GUIComponentTextBox;setText(Ljava/lang/String;)V"),
        index = 0,
        allow = 1
    )
    private String mtsI18n$presetSaved(String text) {
        String prefix = "Station set to preset ";
        return text.startsWith(prefix) ? Texts.get("radio.status.preset_saved", text.substring(prefix.length())) : text;
    }
}
