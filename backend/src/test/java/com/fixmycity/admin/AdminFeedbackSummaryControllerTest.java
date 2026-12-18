package com.fixmycity.admin;

import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.department.Department;
import com.fixmycity.department.DepartmentRepository;
import com.fixmycity.feedback.IssueFeedback;
import com.fixmycity.feedback.IssueFeedbackRepository;
import com.fixmycity.issue.CivicIssue;
import com.fixmycity.issue.CivicIssueRepository;
import com.fixmycity.issue.IssueStatus;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminFeedbackSummaryControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private DepartmentRepository departments;
    @Autowired private CivicIssueRepository issues;
    @Autowired private IssueFeedbackRepository feedback;
    @Autowired private PasswordEncoder encoder;

    @Test
    void departmentAdminSeesOnlyFeedbackForIssuesAssignedToTheirDepartment() throws Exception {
        Department own = createDepartment();
        Department other = createDepartment();
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        admin.assignDepartment(own);
        users.saveAndFlush(admin);
        UserAccount ownEmployee = createEmployee(own);
        UserAccount otherEmployee = createEmployee(other);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        CivicIssue ownIssue = createResolvedIssue(citizen, ownEmployee);
        CivicIssue otherIssue = createResolvedIssue(citizen, otherEmployee);
        feedback.saveAndFlush(new IssueFeedback(ownIssue, citizen, 4, "Good response."));
        feedback.saveAndFlush(new IssueFeedback(otherIssue, citizen, 1, "Slow response."));

        mockMvc.perform(get("/api/v1/admin/dashboard/feedback-summary")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalResponses").value(1))
                .andExpect(jsonPath("$.averageRating").value(4.0))
                .andExpect(jsonPath("$.ratingCounts.4").value(1))
                .andExpect(jsonPath("$.ratingCounts.1").value(0));
    }

    @Test
    void systemAdminSeesSystemWideFeedbackDistribution() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        CivicIssue issue = createResolvedIssue(citizen, null);
        feedback.saveAndFlush(new IssueFeedback(issue, citizen, 5, "Excellent."));

        mockMvc.perform(get("/api/v1/admin/dashboard/feedback-summary")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalResponses").isNumber())
                .andExpect(jsonPath("$.averageRating").isNumber())
                .andExpect(jsonPath("$.ratingCounts.5").isNumber());
    }

    @Test
    void citizensCannotReadAdministrativeFeedbackMetrics() throws Exception {
        UserAccount citizen = createUser(UserRole.CITIZEN);
        mockMvc.perform(get("/api/v1/admin/dashboard/feedback-summary")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isForbidden());
    }

    private CivicIssue createResolvedIssue(UserAccount citizen, UserAccount employee) {
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = new CivicIssue("Feedback dashboard issue", "Resolved for feedback analytics.", category, citizen);
        if (employee != null) issue.assignTo(employee);
        issue.changeStatus(IssueStatus.RESOLVED);
        return issues.saveAndFlush(issue);
    }
    private Department createDepartment() {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        return departments.saveAndFlush(new Department("Feedback Dept " + suffix, "FD" + suffix, "Feedback test department."));
    }
    private UserAccount createEmployee(Department department) {
        UserAccount employee = createUser(UserRole.EMPLOYEE);
        employee.assignDepartment(department);
        return users.saveAndFlush(employee);
    }
    private UserAccount createUser(UserRole role) {
        String email = "feedback-dashboard-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Feedback Dashboard User", email,
                encoder.encode("Strong-Password-123!"), role));
    }
}
