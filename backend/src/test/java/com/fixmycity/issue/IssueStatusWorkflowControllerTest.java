package com.fixmycity.issue;

import com.fixmycity.audit.AuditEvent;
import com.fixmycity.audit.AuditEventRepository;
import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IssueStatusWorkflowControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private CivicIssueRepository issues;
    @Autowired private IssueStatusHistoryRepository history;
    @Autowired private AuditEventRepository auditEvents;
    @Autowired private PasswordEncoder encoder;

    @Test
    void employeeCanAdvanceIssueAndHistoryAndAuditAreRecorded() throws Exception {
        UserAccount citizen = createUser("citizen", UserRole.CITIZEN);
        UserAccount employee = createUser("employee", UserRole.EMPLOYEE);
        CivicIssue issue = createIssue(citizen);

        mockMvc.perform(patch("/api/v1/issues/{id}/status", issue.getId())
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_REVIEW","comment":"Initial review started."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));

        assertThat(history.countByIssueId(issue.getId())).isEqualTo(1);
        assertThat(auditEvents.findAll().stream()
                .filter(event -> issue.getId().equals(event.getResourceId()))
                .map(AuditEvent::getAction).map(Enum::name))
                .contains("ISSUE_STATUS_CHANGED");
    }

    @Test
    void citizenCannotChangeIssueStatus() throws Exception {
        UserAccount citizen = createUser("blocked", UserRole.CITIZEN);
        CivicIssue issue = createIssue(citizen);

        mockMvc.perform(patch("/api/v1/issues/{id}/status", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_REVIEW"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidStatusTransitionReturnsConflict() throws Exception {
        UserAccount employee = createUser("staff", UserRole.EMPLOYEE);
        CivicIssue issue = createIssue(createUser("owner", UserRole.CITIZEN));

        mockMvc.perform(patch("/api/v1/issues/{id}/status", issue.getId())
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"RESOLVED"}
                                """))
                .andExpect(status().isConflict());
    }

    private UserAccount createUser(String prefix, UserRole role) {
        String email = prefix + "-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount(
                "Workflow User", email, encoder.encode("Strong-Password-123!"), role
        ));
    }

    private CivicIssue createIssue(UserAccount citizen) {
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        return issues.saveAndFlush(new CivicIssue(
                "Workflow issue", "Description for workflow testing.", category, citizen
        ));
    }
}
