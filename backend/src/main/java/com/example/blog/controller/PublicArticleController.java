package com.example.blog.controller;

import com.example.blog.common.ApiResponse;
import com.example.blog.common.IpUtil;
import com.example.blog.common.PageResult;
import com.example.blog.service.ArticleService;
import com.example.blog.service.StatsService;
import com.example.blog.vo.ArticleVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/articles")
public class PublicArticleController {

    private final ArticleService articleService;
    private final StatsService statsService;

    public PublicArticleController(ArticleService articleService, StatsService statsService) {
        this.articleService = articleService;
        this.statsService = statsService;
    }

    @GetMapping
    public ApiResponse<PageResult<ArticleVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q) {
        return ApiResponse.ok(articleService.listPublic(page, size, tag, category, q));
    }

    @GetMapping("/{slug}")
    public ApiResponse<ArticleVO> detail(
            @PathVariable String slug,
            @RequestHeader(value = "X-Forwarded-For", required = false) String xForwardedFor,
            HttpServletRequest request) {
        ArticleVO vo = articleService.getPublicBySlug(slug);
        String ip = IpUtil.resolve(xForwardedFor, request.getRemoteAddr());
        boolean counted = statsService.recordView(vo.id(), ip);
        if (counted) {
            vo = vo.withViewCount((vo.viewCount() == null ? 0L : vo.viewCount()) + 1);
        }
        return ApiResponse.ok(vo);
    }
}
