package top.vmct.i18npatches.customnpcs;

import java.util.Set;
import net.minecraft.network.chat.Component;

public final class FactionNames {
    // The same keys that the native player faction screen already looks up.
    private static final Set<String> KNOWN_NAMES = Set.of(
            "Friendly", "Neutral", "Aggressive", "Military Remnants", "Savages");

    private FactionNames() {}

    public static Object[] reputationArgs(Object[] args) {
        String name = (String) args[0];
        if (KNOWN_NAMES.contains(name)) {
            args[0] = Component.m_264568_(name, name);
        }
        return args;
    }

    public static String displayName(String name) {
        return name != null && KNOWN_NAMES.contains(name)
                ? Component.m_264568_(name, name).getString()
                : name;
    }
}
