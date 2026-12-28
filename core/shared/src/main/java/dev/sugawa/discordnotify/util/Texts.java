package dev.sugawa.discordnotify.util;

/** Handles white space like the methods of String since Java 11. */
public final class Texts {
    private Texts() {}

    /** Is there nothing but white space? */
    public static boolean isBlank(String text) {
        return strip(text).isEmpty();
    }

    /** Removes white space from both ends. */
    public static String strip(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && Character.isWhitespace(text.charAt(start))) {
            start++;
        }
        while (start < end && Character.isWhitespace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(start, end);
    }
}
