package com.fixmycity.category.dto;

public record IssueCategoryResponse(
        Long id,
        String name,
        String slug,
        String description
) {
}
