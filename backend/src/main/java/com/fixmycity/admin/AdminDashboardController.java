package com.fixmycity.admin;

import com.fixmycity.admin.dto.AdminDashboardOverview;
import com.fixmycity.admin.dto.CategoryIssueCount;
import com.fixmycity.admin.dto.FeedbackSummary;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@PreAuthorize("hasAnyRole('DEPARTMENT_ADMIN', 'SYSTEM_ADMIN')")
public class AdminDashboardController {
    private final AdminDashboardService dashboardService;
    public AdminDashboardController(AdminDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }
    @GetMapping("/category-breakdown")
    public List<CategoryIssueCount> getCategoryBreakdown(@AuthenticationPrincipal Jwt jwt) {
        return dashboardService.getCategoryBreakdown(jwt.getSubject());
    }

    @GetMapping("/feedback-summary")
    public FeedbackSummary getFeedbackSummary(@AuthenticationPrincipal Jwt jwt) {
        return dashboardService.getFeedbackSummary(jwt.getSubject());
    }

    @GetMapping("/overview")
    public AdminDashboardOverview getOverview(@AuthenticationPrincipal Jwt jwt) {
        return dashboardService.getOverview(jwt.getSubject());
    }
}
