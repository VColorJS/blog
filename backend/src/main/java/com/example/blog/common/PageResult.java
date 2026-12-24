package com.example.blog.common;

import java.util.List;

public record PageResult<T>(List<T> list, long total, int page, int size, int totalPages) {

    public static <T> PageResult<T> of(List<T> list, long total, int page, int size) {
        int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) total / size);
        return new PageResult<>(list, total, page, size, totalPages);
    }
}
