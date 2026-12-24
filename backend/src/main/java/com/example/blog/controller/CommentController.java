package com.example.blog.controller;

import com.example.blog.common.ApiResponse;
import com.example.blog.common.IpUtil;
import com.example.blog.dto.CommentRequest;
import com.example.blog.service.CommentService;
import com.example.blog.vo.CommentVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public ApiResponse<List<CommentVO>> list(@RequestParam Long articleId) {
        return ApiResponse.ok(commentService.listApprovedTree(articleId));
    }

    @PostMapping
    public ApiResponse<Void> submit(
            @Valid @RequestBody CommentRequest req,
            @RequestHeader(value = "X-Forwarded-For", required = false) String xForwardedFor,
            HttpServletRequest request) {
        String ip = IpUtil.resolve(xForwardedFor, request.getRemoteAddr());
        commentService.submit(req, ip);
        return new ApiResponse<>(0, "评论已提交，审核通过后显示", null);
    }
}
