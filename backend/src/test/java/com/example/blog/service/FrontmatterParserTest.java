package com.example.blog.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrontmatterParserTest {

    private final FrontmatterParser parser = new FrontmatterParser();

    @Test
    void parsesFrontmatterAndBody() {
        String doc = "---\ntitle: Hello\ntags:\n  - Java\n  - Spring\ndraft: true\n---\n\n# Body\n\ncontent";
        FrontmatterParser.Parsed parsed = parser.parse(doc);
        assertEquals("Hello", parsed.getAttrs().get("title"));
        assertEquals(2, ((java.util.List<?>) parsed.getAttrs().get("tags")).size());
        assertEquals(true, parsed.getAttrs().get("draft"));
        assertTrue(parsed.getBody().contains("# Body"));
    }

    @Test
    void handlesCrlfAndBom() {
        String doc = "\uFEFF---\r\ntitle: X\r\n---\r\nbody";
        FrontmatterParser.Parsed parsed = parser.parse(doc);
        assertEquals("X", parsed.getAttrs().get("title"));
        assertEquals("body", parsed.getBody());
    }

    @Test
    void treatsDocumentWithoutFrontmatterAsBody() {
        FrontmatterParser.Parsed parsed = parser.parse("# Just markdown");
        assertNull(parsed.getAttrs().get("title"));
        assertEquals("# Just markdown", parsed.getBody());
    }

    @Test
    void invalidYamlFallsBackToWholeDocument() {
        String doc = "---\ntitle: [unclosed\n---\nbody";
        FrontmatterParser.Parsed parsed = parser.parse(doc);
        assertNull(parsed.getAttrs().get("title"));
        assertEquals(doc, parsed.getBody());
    }
}
