package com.example.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ArticleRequest(
        @NotBlank(message = "标题不能为空") @Size(max = 200, message = "标题不能超过 200 字") String title,
        @Size(max = 200, message = "slug 不能超过 200 字符") String slug,
        @NotBlank(message = "正文不能为空") String content,
        @Size(max = 500, message = "摘要不能超过 500 字") String excerpt,
        @Size(max = 500, message = "封面地址不能超过 500 字符") String coverImage,
        String status,
        String publishAt,
        List<Long> tagIds,
        List<Long> categoryIds,
        List<String> tagNames,
        List<String> categoryNames
) {
}
