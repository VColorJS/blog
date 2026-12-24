package com.example.blog.dto;

import jakarta.validation.constraints.NotBlank;

public record ImportRequest(
        @NotBlank(message = "文件名不能为空") String filename,
        @NotBlank(message = "文件内容不能为空") String content
) {
}
