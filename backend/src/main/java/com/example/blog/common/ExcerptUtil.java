package com.example.blog.common;

import java.util.regex.Pattern;

public final class ExcerptUtil {

    private static final Pattern FRONTMATTER = Pattern.compile("\\A---\\s*\\n.*?\\n---\\s*\\n", Pattern.DOTALL);
    private static final Pattern CODE_BLOCK = Pattern.compile("```[\\s\\S]*?```");
    private static final Pattern INLINE_CODE = Pattern.compile("`[^`]*`");
    private static final Pattern IMAGE = Pattern.compile("!\\[[^\\]]*\\]\\([^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]*)\\]\\([^)]*\\)");
    private static final Pattern HTML = Pattern.compile("<[^>]+>");
    private static final Pattern MARKDOWN_SYMBOLS = Pattern.compile("[#>*_~`|-]+");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private ExcerptUtil() {
    }

    public static String fromMarkdown(String markdown, int maxLength) {
        if (markdown == null) {
            return "";
        }
        String text = FRONTMATTER.matcher(markdown).replaceFirst("");
        text = CODE_BLOCK.matcher(text).replaceAll(" ");
        text = INLINE_CODE.matcher(text).replaceAll(" ");
        text = IMAGE.matcher(text).replaceAll(" ");
        text = LINK.matcher(text).replaceAll("$1");
        text = HTML.matcher(text).replaceAll(" ");
        text = MARKDOWN_SYMBOLS.matcher(text).replaceAll(" ");
        text = SPACES.matcher(text).replaceAll(" ").trim();
        if (text.length() > maxLength) {
            return text.substring(0, maxLength).trim() + "…";
        }
        return text;
    }
}
