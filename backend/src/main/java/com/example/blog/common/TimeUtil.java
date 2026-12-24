package com.example.blog.common;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Date;

/**
 * All timestamps handled by the backend are UTC. The API serializes LocalDateTime as an
 * ISO instant (with trailing Z) so the browser can parse them unambiguously.
 */
public final class TimeUtil {

    private TimeUtil() {
    }

    public static LocalDateTime nowUtc() {
        // Truncate sub-second precision: MySQL DATETIME(0) rounds fractions up, which would
        // briefly hide a freshly published article from the "publish_at <= now" check.
        return LocalDateTime.now(ZoneOffset.UTC).withNano(0);
    }

    public static LocalDate todayUtc() {
        return LocalDate.now(ZoneOffset.UTC);
    }

    /**
     * Parse a user/frontmatter supplied timestamp into a UTC LocalDateTime.
     * Accepts ISO instants ("...Z"), offsets ("...+08:00"), or zone-less values (assumed UTC).
     */
    public static LocalDateTime parseToUtcLocal(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim();
        try {
            return OffsetDateTime.parse(s).withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
        } catch (DateTimeParseException ignored) {
        }
        try {
            return Instant.parse(s).atOffset(ZoneOffset.UTC).toLocalDateTime();
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDateTime.parse(s);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDate.parse(s).atStartOfDay();
        } catch (DateTimeParseException ignored) {
        }
        throw new BizException(400, "时间格式不正确: " + raw);
    }

    /**
     * Parse a value coming from YAML frontmatter, which SnakeYAML may have turned into a Date
     * or a String.
     */
    public static LocalDateTime parseFrontmatterDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Date d) {
            return LocalDateTime.ofInstant(d.toInstant(), ZoneOffset.UTC);
        }
        if (value instanceof LocalDate d) {
            return d.atStartOfDay();
        }
        if (value instanceof LocalDateTime d) {
            return d;
        }
        if (value instanceof Instant i) {
            return LocalDateTime.ofInstant(i, ZoneOffset.UTC);
        }
        return parseToUtcLocal(value.toString());
    }
}
