package com.example.blog.controller;

import com.example.blog.common.ApiResponse;
import com.example.blog.common.PageResult;
import com.example.blog.dto.ArticleRequest;
import com.example.blog.dto.ImportRequest;
import com.example.blog.service.ArticleService;
import com.example.blog.vo.ArticleVO;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/admin/articles")
public class AdminArticleController {

    private final ArticleService articleService;

    public AdminArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @GetMapping
    public ApiResponse<PageResult<ArticleVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q) {
        return ApiResponse.ok(articleService.listAdmin(page, size, status, q));
    }

    @GetMapping("/{id}")
    public ApiResponse<ArticleVO> get(@PathVariable Long id) {
        return ApiResponse.ok(articleService.getAdmin(id));
    }

    @PostMapping
    public ApiResponse<ArticleVO> create(@Valid @RequestBody ArticleRequest req, Authentication authentication) {
        Long authorId = (Long) authentication.getPrincipal();
        return ApiResponse.ok(articleService.create(req, authorId));
    }

    @PutMapping("/{id}")
    public ApiResponse<ArticleVO> update(@PathVariable Long id, @Valid @RequestBody ArticleRequest req) {
        return ApiResponse.ok(articleService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        articleService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/import")
    public ApiResponse<ArticleVO> importMarkdown(@Valid @RequestBody ImportRequest req) {
        return ApiResponse.ok(articleService.importMarkdown(req.filename(), req.content()));
    }

    @GetMapping("/{id}/export")
    public ResponseEntity<byte[]> export(@PathVariable Long id) {
        ArticleVO article = articleService.getAdmin(id);
        String markdown = articleService.exportMarkdown(id);
        String filename = (article.slug() == null || article.slug().isBlank() ? "article-" + id : article.slug()) + ".md";
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(new MediaType("text", "markdown", StandardCharsets.UTF_8))
                .body(markdown.getBytes(StandardCharsets.UTF_8));
    }
}
