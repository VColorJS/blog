package com.example.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TaxonomyRequest(
        @NotBlank(message = "名称不能为空") @Size(max = 64, message = "名称不能超过 64 字") String name,
        @Size(max = 100, message = "slug 不能超过 100 字符") String slug
) {
}
