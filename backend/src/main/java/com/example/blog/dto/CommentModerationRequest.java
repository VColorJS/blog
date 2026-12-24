package com.example.blog.dto;

import jakarta.validation.constraints.NotBlank;

public record CommentModerationRequest(
        @NotBlank(message = "状态不能为空") String status
) {
}
