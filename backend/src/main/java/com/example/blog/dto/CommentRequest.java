package com.example.blog.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotNull(message = "文章 ID 不能为空") Long articleId,
        Long parentId,
        @NotBlank(message = "昵称不能为空") @Size(max = 50, message = "昵称不能超过 50 字") String authorName,
        @Email(message = "邮箱格式不正确") @Size(max = 120, message = "邮箱不能超过 120 字") String authorEmail,
        @NotBlank(message = "评论内容不能为空") @Size(max = 2000, message = "评论内容不能超过 2000 字") String content,
        // Honeypot field. Real users never fill it in; bots usually do.
        String website
) {
}
