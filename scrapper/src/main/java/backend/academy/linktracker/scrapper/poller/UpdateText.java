package backend.academy.linktracker.scrapper.poller;

import java.util.regex.Pattern;

final class UpdateText {
    private static final int PREVIEW_LIMIT = 200;
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private UpdateText() {}

    static String preview(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String normalized = WHITESPACE
                .matcher(HTML_TAG.matcher(text).replaceAll(" "))
                .replaceAll(" ")
                .trim();
        if (normalized.length() <= PREVIEW_LIMIT) {
            return normalized;
        }
        return normalized.substring(0, PREVIEW_LIMIT);
    }

    static String fallback(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
