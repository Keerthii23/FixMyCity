package com.fixmycity.category;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IssueCategoryRepository extends JpaRepository<IssueCategory, Long> {

    List<IssueCategory> findAllByActiveTrueOrderBySortOrderAscNameAsc();

    java.util.Optional<IssueCategory> findBySlugIgnoreCaseAndActiveTrue(String slug);
}
