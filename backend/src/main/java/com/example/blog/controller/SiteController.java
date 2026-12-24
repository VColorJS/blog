package com.example.blog.controller;

import com.example.blog.common.ApiResponse;
import com.example.blog.service.SettingsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/site")
public class SiteController {

    private final SettingsService settingsService;

    public SiteController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public ApiResponse<Map<String, String>> siteInfo() {
        return ApiResponse.ok(settingsService.getPublic());
    }
}
