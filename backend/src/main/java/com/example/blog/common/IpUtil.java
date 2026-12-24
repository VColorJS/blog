package com.example.blog.common;

public final class IpUtil {

    private IpUtil() {
    }

    public static String resolve(String xForwardedFor, String remoteAddr) {
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            String first = xForwardedFor.split(",")[0].trim();
            if (!first.isEmpty()) {
                return first;
            }
        }
        return remoteAddr == null ? "unknown" : remoteAddr;
    }
}
