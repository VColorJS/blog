package com.example.blog.service;

import com.example.blog.common.BizException;
import com.example.blog.common.PageResult;
import com.example.blog.common.TimeUtil;
import com.example.blog.dto.CommentRequest;
import com.example.blog.entity.Article;
import com.example.blog.entity.Comment;
import com.example.blog.mapper.ArticleMapper;
import com.example.blog.mapper.CommentMapper;
import com.example.blog.vo.CommentVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CommentService {

    private static final Logger log = LoggerFactory.getLogger(CommentService.class);
    private static final Set<String> MODERATION_STATUSES = Set.of("PENDING", "APPROVED", "REJECTED");
    private static final int RATE_LIMIT_PER_MINUTE = 5;
    private static final long RATE_WINDOW_MS = 60_000L;

    private final CommentMapper commentMapper;
    private final ArticleMapper articleMapper;
    private final ConcurrentHashMap<String, Deque<Long>> rateBuckets = new ConcurrentHashMap<>();

    public CommentService(CommentMapper commentMapper, ArticleMapper articleMapper) {
        this.commentMapper = commentMapper;
        this.articleMapper = articleMapper;
    }

    public List<CommentVO> listApprovedTree(Long articleId) {
        List<Comment> comments = commentMapper.selectApprovedByArticle(articleId);
        Map<Long, CommentVO> byId = new LinkedHashMap<>();
        for (Comment comment : comments) {
            CommentVO vo = new CommentVO();
            vo.setId(comment.getId());
            vo.setParentId(comment.getParentId());
            vo.setAuthorName(comment.getAuthorName());
            vo.setContent(comment.getContent());
            vo.setCreatedAt(comment.getCreatedAt());
            byId.put(comment.getId(), vo);
        }
        List<CommentVO> roots = new ArrayList<>();
        for (Comment comment : comments) {
            CommentVO vo = byId.get(comment.getId());
            CommentVO parent = comment.getParentId() == null ? null : byId.get(comment.getParentId());
            if (parent != null) {
                parent.getChildren().add(vo);
            } else {
                roots.add(vo);
            }
        }
        return roots;
    }

    @Transactional
    public void submit(CommentRequest req, String ip) {
        // Honeypot: silently accept (and drop) spam without telling the bot.
        if (req.website() != null && !req.website().isBlank()) {
            return;
        }
        if (articleMapper.countVisibleById(req.articleId()) == 0) {
            throw new BizException(404, "文章不存在或尚未发布");
        }
        if (req.parentId() != null) {
            Comment parent = commentMapper.selectById(req.parentId());
            if (parent == null || !parent.getArticleId().equals(req.articleId())
                    || !"APPROVED".equals(parent.getStatus())) {
                throw new BizException(400, "回复的评论不存在或尚未通过审核");
            }
        }
        String content = req.content().trim();
        if (content.isEmpty()) {
            throw new BizException(400, "评论内容不能为空");
        }
        rateLimit(ip);

        Comment comment = new Comment();
        comment.setArticleId(req.articleId());
        comment.setParentId(req.parentId());
        comment.setAuthorName(req.authorName().trim());
        comment.setAuthorEmail(req.authorEmail() == null || req.authorEmail().isBlank() ? null : req.authorEmail().trim());
        comment.setContent(content);
        comment.setStatus("PENDING");
        comment.setIp(ip);
        comment.setCreatedAt(TimeUtil.nowUtc());
        commentMapper.insert(comment);
    }

    private void rateLimit(String ip) {
        String key = ip == null ? "unknown" : ip;
        long now = System.currentTimeMillis();
        Deque<Long> bucket = rateBuckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (bucket) {
            while (!bucket.isEmpty() && now - bucket.peekFirst() > RATE_WINDOW_MS) {
                bucket.pollFirst();
            }
            if (bucket.size() >= RATE_LIMIT_PER_MINUTE) {
                throw new BizException(429, "评论过于频繁，请稍后再试");
            }
            bucket.addLast(now);
        }
        if (rateBuckets.size() > 10000) {
            try {
                rateBuckets.entrySet().removeIf(e -> {
                    Deque<Long> b = e.getValue();
                    synchronized (b) {
                        return b.isEmpty() || now - b.peekLast() > RATE_WINDOW_MS;
                    }
                });
            } catch (Exception ex) {
                log.debug("rate bucket cleanup skipped: {}", ex.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------ admin

    public PageResult<Comment> listAdmin(int page, int size, String status) {
        page = Math.max(1, page);
        size = Math.min(Math.max(size, 1), 100);
        String st = status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
        if (st != null && !MODERATION_STATUSES.contains(st)) {
            throw new BizException(400, "无效的评论状态");
        }
        long total = commentMapper.countAdmin(st);
        List<Comment> list = total == 0 ? List.of() : commentMapper.selectAdminList((page - 1) * size, size, st);
        return PageResult.of(list, total, page, size);
    }

    public void moderate(Long id, String status) {
        String st = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!MODERATION_STATUSES.contains(st)) {
            throw new BizException(400, "无效的评论状态");
        }
        if (commentMapper.selectById(id) == null) {
            throw new BizException(404, "评论不存在");
        }
        commentMapper.updateStatus(id, st);
    }

    @Transactional
    public void delete(Long id) {
        if (commentMapper.selectById(id) == null) {
            throw new BizException(404, "评论不存在");
        }
        commentMapper.deleteById(id);
    }

    public long countByStatus(String status) {
        return commentMapper.countByStatus(status);
    }
}
