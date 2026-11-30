package top.vmct.i18npatches.openpartiesandclaims;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class Texts {
    private static final String WILDERNESS_KEY = "gui.xaero_pac_title_wilderness";
    private static final String WELCOME_FORMAT_KEY = "gui.xaero.claims_welcome_message_format";

    private Texts() {
    }

    public static MutableComponent rank(String original) {
        // Translate displayed ranks only. Command arguments and persisted rank identifiers keep their original values.
        String key = switch (original) {
            case "MEMBER" -> "member";
            case "CLAIMER" -> "claimer";
            case "MODERATOR" -> "moderator";
            case "ADMIN" -> "admin";
            case "OWNER" -> "owner";
            default -> null;
        };
        return key == null
                ? Component.m_237113_(original)
                : Component.m_264568_("vmct_i18n_openpartiesandclaims.rank." + key, original);
    }

    public static Component wildernessWelcomeName(Component original) {
        if (!(original.m_214077_() instanceof TranslatableContents contents)
                || !WILDERNESS_KEY.equals(contents.m_237508_())) {
            return original;
        }
        MutableComponent translation = Component.m_264568_(WILDERNESS_KEY, "Wilderness")
                .m_6270_(original.m_7383_());
        translation.m_7360_().addAll(original.m_7360_());
        return translation;
    }

    public static MutableComponent claimWelcome(String key, Object[] arguments) {
        if (WELCOME_FORMAT_KEY.equals(key)) {
            return Component.m_264642_(key, "%2$s %1$s %2$s", arguments);
        }
        return Component.m_237110_(key, arguments);
    }
}
