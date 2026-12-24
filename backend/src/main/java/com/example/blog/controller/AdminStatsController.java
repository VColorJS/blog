package com.example.blog.controller;

import com.example.blog.common.ApiResponse;
import com.example.blog.service.StatsService;
import com.example.blog.vo.StatsVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/stats")
public class AdminStatsController {

    private final StatsService statsService;

    public AdminStatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping
    public ApiResponse<StatsVO> stats() {
        return ApiResponse.ok(statsService.stats());
    }
}
