package dev.sugawa.discordbridge.discord.incoming;

/** Minecraftのチャットに出す前の文字列の掃除と省略. */
final class ChatText {
    private static final String ELLIPSIS = "…";

    private ChatText() {}

    /** 改行と制御文字を空白か削除にし, 装飾の § と双方向の制御文字を取り除く. 対にならないサロゲートは U+FFFD にする. */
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

    /** コードポイントで limit を数え, 超えた分を … にする. サロゲートペアは切らない. */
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
            cleaned.append('�');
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
