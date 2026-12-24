package com.example.blog.controller;

import com.example.blog.common.ApiResponse;
import com.example.blog.service.SettingsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/settings")
public class AdminSettingController {

    private final SettingsService settingsService;

    public AdminSettingController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public ApiResponse<Map<String, String>> get() {
        return ApiResponse.ok(settingsService.getAll());
    }

    @PutMapping
    public ApiResponse<Map<String, String>> update(@RequestBody Map<String, String> settings) {
        settingsService.update(settings);
        return ApiResponse.ok(settingsService.getAll());
    }
}
