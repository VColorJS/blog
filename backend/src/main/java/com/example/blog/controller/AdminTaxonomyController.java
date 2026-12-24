package com.example.blog.controller;

import com.example.blog.common.ApiResponse;
import com.example.blog.dto.TaxonomyRequest;
import com.example.blog.service.TaxonomyService;
import com.example.blog.vo.CategoryVO;
import com.example.blog.vo.TagVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminTaxonomyController {

    private final TaxonomyService taxonomyService;

    public AdminTaxonomyController(TaxonomyService taxonomyService) {
        this.taxonomyService = taxonomyService;
    }

    @PostMapping("/tags")
    public ApiResponse<TagVO> createTag(@Valid @RequestBody TaxonomyRequest req) {
        return ApiResponse.ok(taxonomyService.createTag(req));
    }

    @PutMapping("/tags/{id}")
    public ApiResponse<TagVO> updateTag(@PathVariable Long id, @Valid @RequestBody TaxonomyRequest req) {
        return ApiResponse.ok(taxonomyService.updateTag(id, req));
    }

    @DeleteMapping("/tags/{id}")
    public ApiResponse<Void> deleteTag(@PathVariable Long id) {
        taxonomyService.deleteTag(id);
        return ApiResponse.ok();
    }

    @PostMapping("/categories")
    public ApiResponse<CategoryVO> createCategory(@Valid @RequestBody TaxonomyRequest req) {
        return ApiResponse.ok(taxonomyService.createCategory(req));
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<CategoryVO> updateCategory(@PathVariable Long id, @Valid @RequestBody TaxonomyRequest req) {
        return ApiResponse.ok(taxonomyService.updateCategory(id, req));
    }

    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        taxonomyService.deleteCategory(id);
        return ApiResponse.ok();
    }
}
