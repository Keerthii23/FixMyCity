package com.fixmycity.category;

import com.fixmycity.category.dto.IssueCategoryResponse;
import com.fixmycity.common.exception.ResourceNotFoundException;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class IssueCategoryService {

    private final IssueCategoryRepository issueCategoryRepository;

    public IssueCategoryService(IssueCategoryRepository issueCategoryRepository) {
        this.issueCategoryRepository = issueCategoryRepository;
    }

    public IssueCategoryResponse getActiveCategory(String slug) {
        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException("A category slug is required.");
        }
        String normalizedSlug = slug.trim().toLowerCase(Locale.ROOT);
        IssueCategory category = issueCategoryRepository.findBySlugIgnoreCaseAndActiveTrue(normalizedSlug)
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue category was not found."));
        return toResponse(category);
    }

    private IssueCategoryResponse toResponse(IssueCategory category) {
        return new IssueCategoryResponse(category.getId(), category.getName(),
                category.getSlug(), category.getDescription());
    }

    public List<IssueCategoryResponse> getActiveCategories() {
        return issueCategoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc()
                .stream()
                .map(category -> new IssueCategoryResponse(
                        category.getId(),
                        category.getName(),
                        category.getSlug(),
                        category.getDescription()
                ))
                .toList();
    }
}
