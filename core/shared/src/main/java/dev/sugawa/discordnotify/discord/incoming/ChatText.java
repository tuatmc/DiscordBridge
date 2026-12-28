package dev.sugawa.discordnotify.discord.incoming;

/** Cleans and shortens text for the Minecraft chat. */
final class ChatText {
    private static final String ELLIPSIS = "…";

    private ChatText() {}

    /** Turns line breaks into spaces, removes control characters, § and bidi controls, and replaces lone surrogates by U+FFFD. */
    static String clean(String text) {
        StringBuilder cleaned = new StringBuilder(text.length());
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            index += Character.charCount(codePoint);
            if (codePoint == '\r' && index < text.length() && text.charAt(index) == '\n') {
                continue;
            }
            appendCleaned(cleaned, codePoint);
        }
        return cleaned.toString();
    }

    /** Shortens to limit code points followed by "…". Does not cut surrogate pairs. */
    static String truncate(String text, int limit) {
        if (text.length() <= limit || text.codePointCount(0, text.length()) <= limit) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, limit)) + ELLIPSIS;
    }

    private static void appendCleaned(StringBuilder cleaned, int codePoint) {
        if (codePoint == '§' || isBidirectionalControl(codePoint)) {
            return;
        }
        if (isLineBreak(codePoint) || codePoint == '\t') {
            cleaned.append(' ');
        } else if (Character.isSurrogate((char) codePoint) && codePoint <= Character.MAX_VALUE) {
            cleaned.append('\uFFFD');
        } else if (!Character.isISOControl(codePoint)) {
            cleaned.appendCodePoint(codePoint);
        }
    }

    private static boolean isBidirectionalControl(int codePoint) {
        return (codePoint >= 0x202A && codePoint <= 0x202E)
                || (codePoint >= 0x2066 && codePoint <= 0x2069)
                || codePoint == 0x200E
                || codePoint == 0x200F
                || codePoint == 0x061C;
    }

    private static boolean isLineBreak(int codePoint) {
        return codePoint == '\n'
                || codePoint == '\r'
                || codePoint == 0x85
                || codePoint == 0x2028
                || codePoint == 0x2029;
    }
}
