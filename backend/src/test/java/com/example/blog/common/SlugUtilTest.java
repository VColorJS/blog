package com.example.blog.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlugUtilTest {

    @Test
    void slugifiesAsciiTitle() {
        assertEquals("hello-spring-boot-3", SlugUtil.slugify("Hello, Spring Boot 3!"));
    }

    @Test
    void keepsChineseCharacters() {
        assertEquals("我的第一篇博客", SlugUtil.slugify("我的第一篇博客"));
    }

    @Test
    void collapsesPunctuationAndTrimsDashes() {
        assertEquals("a-b", SlugUtil.slugify("  a --- b  "));
        assertEquals("", SlugUtil.slugify("!!!"));
    }

    @Test
    void truncatesLongSlug() {
        String slug = SlugUtil.slugify("a".repeat(200));
        assertFalse(slug.isEmpty());
        assertTrue(slug.length() <= 80);
    }
}
