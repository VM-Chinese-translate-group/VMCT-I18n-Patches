package top.vmct.i18npatches.theoneprobe;

import java.util.Locale;
import net.minecraft.client.resources.language.I18n;

public final class Texts {
    private Texts() {}

    public static String literal(String key, String fallback) {
        String translated = I18n.m_118938_(key);
        return translated.equals(key) ? fallback : translated;
    }

    public static String format(int value, String key, String fallback) {
        return translate(key, fallback, value);
    }

    public static String format(String value, String key, String fallback) {
        return translate(key, fallback, value);
    }

    public static String format(Integer value, String key, String fallback) {
        return translate(key, fallback, value);
    }

    public static String format(String first, String second, String key, String fallback) {
        return translate(key, fallback, first, second);
    }

    private static String translate(String key, String fallback, Object... args) {
        String translated = I18n.m_118938_(key, args);
        if (!translated.equals(key) && !translated.startsWith("Format error: ")) {
            return translated;
        }
        return String.format(Locale.ROOT, fallback, args);
    }
}
