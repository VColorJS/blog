package com.example.blog.service;

import com.example.blog.common.TimeUtil;
import com.example.blog.entity.Article;
import com.example.blog.mapper.ArticleMapper;
import com.example.blog.mapper.CommentMapper;
import com.example.blog.mapper.PageViewMapper;
import com.example.blog.vo.ArticleStat;
import com.example.blog.vo.DailyView;
import com.example.blog.vo.StatsVO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class StatsService {

    private static final long VIEW_DEDUP_WINDOW_MS = 30 * 60 * 1000L;
    private static final int TREND_DAYS = 14;

    private final ArticleMapper articleMapper;
    private final PageViewMapper pageViewMapper;
    private final CommentMapper commentMapper;
    private final ConcurrentHashMap<String, Long> lastViewAt = new ConcurrentHashMap<>();

    public StatsService(ArticleMapper articleMapper, PageViewMapper pageViewMapper, CommentMapper commentMapper) {
        this.articleMapper = articleMapper;
        this.pageViewMapper = pageViewMapper;
        this.commentMapper = commentMapper;
    }

    /**
     * Record one view for the article, deduplicated by client IP in a 30 minute window.
     *
     * @return true if the view was counted.
     */
    public boolean recordView(Long articleId, String ip) {
        String key = articleId + "|" + (ip == null || ip.isBlank() ? "unknown" : ip);
        long now = System.currentTimeMillis();
        boolean[] counted = {false};
        lastViewAt.compute(key, (k, previous) -> {
            if (previous == null || now - previous > VIEW_DEDUP_WINDOW_MS) {
                counted[0] = true;
                return now;
            }
            return previous;
        });
        if (!counted[0]) {
            return false;
        }
        articleMapper.incrementViewCount(articleId);
        pageViewMapper.upsert(articleId, TimeUtil.todayUtc());
        if (lastViewAt.size() > 50000) {
            lastViewAt.entrySet().removeIf(e -> now - e.getValue() > VIEW_DEDUP_WINDOW_MS);
        }
        return true;
    }

    public StatsVO stats() {
        long totalViews = articleMapper.sumViewCount();
        long articleCount = safeCount(articleMapper.selectCount(null));
        long publishedCount = articleMapper.countByStatus("PUBLISHED");
        long draftCount = articleMapper.countByStatus("DRAFT");
        long scheduledCount = articleMapper.countByStatus("SCHEDULED");
        long commentCount = safeCount(commentMapper.selectCount(null));
        long pendingComments = commentMapper.countByStatus("PENDING");

        List<ArticleStat> topArticles = new ArrayList<>();
        for (Article article : articleMapper.selectTopArticles(5)) {
            topArticles.add(new ArticleStat(article.getId(), article.getSlug(), article.getTitle(), article.getViewCount()));
        }

        LocalDate today = TimeUtil.todayUtc();
        LocalDate from = today.minusDays(TREND_DAYS - 1);
        Map<LocalDate, Long> byDate = new HashMap<>();
        for (DailyView view : pageViewMapper.selectDailyViews(from)) {
            byDate.put(view.getDate(), view.getViews() == null ? 0L : view.getViews());
        }
        List<DailyView> dailyViews = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(today); date = date.plusDays(1)) {
            DailyView view = new DailyView();
            view.setDate(date);
            view.setViews(byDate.getOrDefault(date, 0L));
            dailyViews.add(view);
        }

        return new StatsVO(totalViews, articleCount, publishedCount, draftCount, scheduledCount,
                commentCount, pendingComments, topArticles, dailyViews);
    }

    private static long safeCount(Long value) {
        return value == null ? 0L : value;
    }
}
