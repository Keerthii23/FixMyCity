package com.fixmycity.category;

import com.fixmycity.category.dto.IssueCategoryResponse;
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
