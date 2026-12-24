package com.example.blog.common;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TimeUtilTest {

    @Test
    void parsesUtcInstant() {
        LocalDateTime t = TimeUtil.parseToUtcLocal("2026-12-24T02:00:00Z");
        assertEquals(LocalDateTime.of(2026, 12, 24, 2, 0), t);
    }

    @Test
    void convertsOffsetToUtc() {
        LocalDateTime t = TimeUtil.parseToUtcLocal("2026-12-24T10:00:00+08:00");
        assertEquals(LocalDateTime.of(2026, 12, 24, 2, 0), t);
    }

    @Test
    void handlesBlankAndInvalid() {
        assertNull(TimeUtil.parseToUtcLocal(null));
        assertNull(TimeUtil.parseToUtcLocal("  "));
        assertThrows(BizException.class, () -> TimeUtil.parseToUtcLocal("not-a-date"));
    }

    @Test
    void handlesYamlDate() {
        Date date = Date.from(java.time.Instant.parse("2026-12-24T02:00:00Z"));
        assertEquals(LocalDateTime.of(2026, 12, 24, 2, 0), TimeUtil.parseFrontmatterDate(date));
    }

    @Test
    void nowUtcHasNoSubsecondNoise() {
        assertEquals(0, TimeUtil.nowUtc().getNano());
    }
}
