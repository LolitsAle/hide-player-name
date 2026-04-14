package dev.ngothanhson.serverhide.util;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;

public final class ComponentUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("#[0-9a-fA-F]{6}");

    private ComponentUtil() {
    }

    public static Component parseHexSegments(String raw, Map<String, String> placeholders) {
        String resolved = applyPlaceholders(raw, placeholders);
        Matcher matcher = HEX_PATTERN.matcher(resolved);
        TextComponent.Builder builder = Component.text();

        TextColor currentColor = null;
        int cursor = 0;

        while (matcher.find()) {
            if (matcher.start() > cursor) {
                String segment = resolved.substring(cursor, matcher.start());
                builder.append(currentColor == null ? Component.text(segment) : Component.text(segment, currentColor));
            }

            currentColor = TextColor.fromHexString(matcher.group());
            cursor = matcher.end();
        }

        if (cursor < resolved.length()) {
            String segment = resolved.substring(cursor);
            builder.append(currentColor == null ? Component.text(segment) : Component.text(segment, currentColor));
        }

        return builder.build();
    }

    private static String applyPlaceholders(String raw, Map<String, String> placeholders) {
        String resolved = raw;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            resolved = resolved.replace("<" + entry.getKey() + ">", entry.getValue());
        }
        return resolved;
    }
}
