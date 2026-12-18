package com.fixmycity.admin;

import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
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
class AdminDashboardControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private CivicIssueRepository issues;
    @Autowired private PasswordEncoder encoder;

    @Test
    void systemAdminCanViewAggregatedIssueAndAccountCounts() throws Exception {
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        issues.saveAndFlush(new CivicIssue("Dashboard open issue", "An issue for dashboard metrics.", category, citizen));

        mockMvc.perform(get("/api/v1/admin/dashboard/overview")
                        .with(jwt().jwt(token -> token.subject("admin@example.test"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIssues").isNumber())
                .andExpect(jsonPath("$.totalAccounts").isNumber())
                .andExpect(jsonPath("$.issuesByStatus.OPEN").isNumber())
                .andExpect(jsonPath("$.generatedAt").exists());
    }

    @Test
    void citizensCannotAccessAdministrativeDashboard() throws Exception {
        UserAccount citizen = createUser(UserRole.CITIZEN);
        mockMvc.perform(get("/api/v1/admin/dashboard/overview")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isForbidden());
    }

    private UserAccount createUser(UserRole role) {
        String email = "dashboard-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Dashboard User", email, encoder.encode("Strong-Password-123!"), role));
    }
}
