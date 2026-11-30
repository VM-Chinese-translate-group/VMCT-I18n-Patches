package top.vmct.i18npatches.mts;

import net.minecraft.client.resources.language.I18n;
import top.vmct.i18npatches.VmctI18nPatches;

public final class Texts {
    private Texts() {
    }

    public static String get(String key, Object... arguments) {
        return I18n.m_118938_(VmctI18nPatches.ID + ".mts." + key, arguments);
    }

    public static String literal(String key, String fallback) {
        String fullKey = VmctI18nPatches.ID + ".mts." + key;
        return I18n.m_118936_(fullKey) ? I18n.m_118938_(fullKey) : fallback;
    }

    public static String packLabel(String pack, String category, String original) {
        if (pack == null || original == null) return original;
        String visible = original.replaceAll("§[0-9a-fk-or]", "");
        String label = visible.replaceAll("[^A-Za-z0-9_.-]+", "_");
        return literal("pack." + pack + "." + category + "." + label, original);
    }
}
