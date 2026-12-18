package com.fixmycity.category;

import com.fixmycity.category.dto.IssueCategoryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class IssueCategoryController {

    private final IssueCategoryService issueCategoryService;

    public IssueCategoryController(IssueCategoryService issueCategoryService) {
        this.issueCategoryService = issueCategoryService;
    }

    @GetMapping
    public List<IssueCategoryResponse> getCategories() {
        return issueCategoryService.getActiveCategories();
    }
}
