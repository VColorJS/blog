package com.example.blog.vo;

import java.time.LocalDateTime;
import java.util.List;

public record ArticleVO(
        Long id,
        String slug,
        String title,
        String excerpt,
        String coverImage,
        String status,
        LocalDateTime publishAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long viewCount,
        Long authorId,
        String content,
        List<TagVO> tags,
        List<CategoryVO> categories
) {
    public ArticleVO withViewCount(long newCount) {
        return new ArticleVO(id, slug, title, excerpt, coverImage, status, publishAt, createdAt, updatedAt,
                newCount, authorId, content, tags, categories);
    }
}
