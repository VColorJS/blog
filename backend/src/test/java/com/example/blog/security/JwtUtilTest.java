package com.example.blog.security;

import com.example.blog.config.AppProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtUtilTest {

    private JwtUtil jwtUtil() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("unit-test-secret-key-that-is-long-enough-0123456789");
        props.getJwt().setExpireDays(1);
        return new JwtUtil(props);
    }

    @Test
    void generatesAndParsesToken() {
        JwtUtil util = jwtUtil();
        String token = util.generateToken(42L, "admin@example.com", "ADMIN");
        Claims claims = util.parse(token);
        assertNotNull(claims);
        assertEquals("42", claims.getSubject());
        assertEquals("admin@example.com", claims.get("email", String.class));
        assertEquals("ADMIN", claims.get("role", String.class));
    }

    @Test
    void rejectsGarbageToken() {
        assertNull(jwtUtil().parse("not-a-jwt"));
        assertNull(jwtUtil().parse(null));
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() {
        AppProperties other = new AppProperties();
        other.getJwt().setSecret("a-different-secret-key-that-is-also-long-enough-987654");
        String foreign = new JwtUtil(other).generateToken(1L, "a@b.c", "ADMIN");
        assertNull(jwtUtil().parse(foreign));
    }
}
