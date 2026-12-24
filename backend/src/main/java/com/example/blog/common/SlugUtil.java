package com.example.blog.common;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlugUtil {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private SlugUtil() {
    }

    /**
     * Turn a title into a URL friendly slug. ASCII is lowercased; CJK and other letters are kept,
     * because the rest of the world is not limited to A-Z.
     */
    public static String slugify(String input) {
        if (input == null) {
            return "";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        normalized = DIACRITICS.matcher(normalized).replaceAll("");
        String lower = normalized.toLowerCase(Locale.ROOT).trim();
        StringBuilder sb = new StringBuilder();
        boolean lastDash = false;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                sb.append(c);
                lastDash = false;
            } else if (c == ' ' || c == '-' || c == '_' || c == '/' || c == '.' || c == ':' || c == ',') {
                if (!lastDash && sb.length() > 0) {
                    sb.append('-');
                    lastDash = true;
                }
            }
        }
        String slug = sb.toString();
        while (slug.endsWith("-")) {
            slug = slug.substring(0, slug.length() - 1);
        }
        if (slug.length() > 80) {
            slug = slug.substring(0, 80);
            while (slug.endsWith("-")) {
                slug = slug.substring(0, slug.length() - 1);
            }
        }
        return slug;
    }
}
