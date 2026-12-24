package com.example.blog.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExcerptUtilTest {

    @Test
    void stripsMarkdownSyntax() {
        String md = "# 标题\n\n这是**加粗**和[链接](https://example.com)以及 `code`。";
        String excerpt = ExcerptUtil.fromMarkdown(md, 100);
        assertFalse(excerpt.contains("#"));
        assertFalse(excerpt.contains("**"));
        assertFalse(excerpt.contains("]("));
        assertTrue(excerpt.contains("标题"));
        assertTrue(excerpt.contains("链接"));
    }

    @Test
    void stripsCodeBlocksAndTruncates() {
        String excerpt = ExcerptUtil.fromMarkdown("intro\n\n```java\nSystem.out.println();\n```\n" + "x".repeat(300), 50);
        assertFalse(excerpt.contains("System"));
        assertTrue(excerpt.length() <= 52);
    }
}
