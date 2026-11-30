package top.vmct.i18npatches.mts;

import net.minecraft.locale.Language;
import top.vmct.i18npatches.VmctI18nPatches;

public final class PackReadouts {
    public record Readout(String key, String numberFormat, String english) {
        String render(String original, Object[] values) {
            String label = Language.m_128107_().m_118919_(VmctI18nPatches.ID + ".mts." + key, english);
            if (label.equals(english)) return String.format(original, values);
            return numberFormat.isEmpty() ? label : Texts.get(key, String.format(numberFormat, values));
        }
    }

    private PackReadouts() {}

    public static String format(String pack, String item, String format, Object[] values) {
        Readout readout = ReadoutSources.find(pack, item, format);
        return readout == null ? String.format(format, values) : readout.render(format, values);
    }
}
