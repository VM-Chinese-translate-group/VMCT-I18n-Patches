package top.vmct.i18npatches.mts;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record MessageTemplate(String key, Pattern pattern) {
    private static final Pattern ARGUMENT = Pattern.compile("%s");

    public MessageTemplate(String key, String source) {
        this(key, compile(source));
    }

    private static Pattern compile(String source) {
        Matcher arguments = ARGUMENT.matcher(source);
        StringBuilder regex = new StringBuilder();
        int position = 0;
        while (arguments.find()) {
            regex.append(Pattern.quote(source.substring(position, arguments.start()))).append("(.*?)");
            position = arguments.end();
        }
        regex.append(Pattern.quote(source.substring(position)));
        return Pattern.compile(regex.toString(), Pattern.DOTALL);
    }

    public static String translate(String original, List<MessageTemplate> templates) {
        if (original != null) {
            for (MessageTemplate template : templates) {
                Matcher match = template.pattern.matcher(original);
                if (match.matches()) {
                    Object[] arguments = new Object[match.groupCount()];
                    for (int i = 0; i < arguments.length; ++i) {
                        arguments[i] = match.group(i + 1);
                    }
                    return Texts.get(template.key, arguments);
                }
            }
        }
        return original;
    }
}
