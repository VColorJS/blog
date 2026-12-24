package com.example.blog.vo;

import java.util.List;

public record StatsVO(
        long totalViews,
        long articleCount,
        long publishedCount,
        long draftCount,
        long scheduledCount,
        long commentCount,
        long pendingComments,
        List<ArticleStat> topArticles,
        List<DailyView> dailyViews
) {
}
