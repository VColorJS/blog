package com.example.blog.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Splits a Markdown document into YAML frontmatter attributes and the body.
 * If the frontmatter is missing or invalid the whole document is treated as the body
 * (never fails hard, so a sloppy export can still be imported).
 */
@Component
public class FrontmatterParser {

    private static final Logger log = LoggerFactory.getLogger(FrontmatterParser.class);

    public Parsed parse(String content) {
        Parsed parsed = new Parsed();
        String text = content == null ? "" : content.replace("\r\n", "\n").replace("\r", "\n");
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        String[] lines = text.split("\n", -1);
        if (lines.length > 2 && lines[0].trim().equals("---")) {
            int end = -1;
            for (int i = 1; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.equals("---") || line.equals("...")) {
                    end = i;
                    break;
                }
            }
            if (end > 0) {
                String yamlText = String.join("\n", java.util.Arrays.copyOfRange(lines, 1, end));
                try {
                    Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
                    Object loaded = yaml.load(yamlText);
                    if (loaded instanceof Map<?, ?> map) {
                        for (Map.Entry<?, ?> entry : map.entrySet()) {
                            parsed.attrs.put(String.valueOf(entry.getKey()), entry.getValue());
                        }
                    }
                    parsed.body = String.join("\n", java.util.Arrays.copyOfRange(lines, end + 1, lines.length));
                    return parsed;
                } catch (Exception e) {
                    log.warn("Invalid frontmatter, treating whole document as body: {}", e.getMessage());
                }
            }
        }
        parsed.body = text;
        return parsed;
    }

    public static class Parsed {
        private final Map<String, Object> attrs = new LinkedHashMap<>();
        private String body = "";

        public Map<String, Object> getAttrs() {
            return attrs;
        }

        public String getBody() {
            return body;
        }
    }
}
