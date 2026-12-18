package com.fixmycity.issue;

import com.fixmycity.audit.AuditEvent;
import com.fixmycity.audit.AuditEventRepository;
import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.department.Department;
import com.fixmycity.department.DepartmentRepository;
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
import static org.springframework.security.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IssueStatusWorkflowControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private DepartmentRepository departments;
    @Autowired private CivicIssueRepository issues;
    @Autowired private IssueStatusHistoryRepository history;
    @Autowired private AuditEventRepository auditEvents;
    @Autowired private PasswordEncoder encoder;

    @Test
    void employeeCanAdvanceAnIssueAssignedToTheirAccount() throws Exception {
        UserAccount citizen = createUser("citizen", UserRole.CITIZEN);
        UserAccount employee = createEmployee(createDepartment());
        CivicIssue issue = createIssue(citizen);
        issue.assignTo(employee);
        issue = issues.saveAndFlush(issue);
        Long issueId = issue.getId();

        mockMvc.perform(patch("/api/v1/issues/{id}/status", issueId)
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_PROGRESS","comment":"Work has started."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        assertThat(history.countByIssueId(issueId)).isEqualTo(1);
        assertThat(auditEvents.findAll().stream()
                .filter(event -> issueId.equals(event.getResourceId()))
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
                        .content("{\"status\":\"IN_REVIEW\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCannotUpdateAnIssueAssignedToAnotherEmployee() throws Exception {
        UserAccount citizen = createUser("owner", UserRole.CITIZEN);
        UserAccount actor = createEmployee(createDepartment());
        UserAccount assignee = createEmployee(createDepartment());
        CivicIssue issue = createIssue(citizen);
        issue.assignTo(assignee);
        issue = issues.saveAndFlush(issue);

        mockMvc.perform(patch("/api/v1/issues/{id}/status", issue.getId())
                        .with(jwt().jwt(token -> token.subject(actor.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void departmentAdminCannotUpdateIssuesAssignedOutsideTheirDepartment() throws Exception {
        UserAccount citizen = createUser("department-owner", UserRole.CITIZEN);
        Department adminDepartment = createDepartment();
        Department otherDepartment = createDepartment();
        UserAccount departmentAdmin = createUser("dept-admin", UserRole.DEPARTMENT_ADMIN);
        departmentAdmin.assignDepartment(adminDepartment);
        users.saveAndFlush(departmentAdmin);
        UserAccount employee = createEmployee(otherDepartment);
        CivicIssue issue = createIssue(citizen);
        issue.assignTo(employee);
        issue = issues.saveAndFlush(issue);

        mockMvc.perform(patch("/api/v1/issues/{id}/status", issue.getId())
                        .with(jwt().jwt(token -> token.subject(departmentAdmin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidStatusTransitionReturnsConflictForTheAssignedEmployee() throws Exception {
        UserAccount employee = createEmployee(createDepartment());
        CivicIssue issue = createIssue(createUser("invalid-owner", UserRole.CITIZEN));
        issue.assignTo(employee);
        issue = issues.saveAndFlush(issue);

        mockMvc.perform(patch("/api/v1/issues/{id}/status", issue.getId())
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isConflict());
    }

    private UserAccount createUser(String prefix, UserRole role) {
        String email = prefix + "-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Workflow User", email,
                encoder.encode("Strong-Password-123!"), role));
    }
    private UserAccount createEmployee(Department department) {
        UserAccount employee = createUser("employee", UserRole.EMPLOYEE);
        employee.assignDepartment(department);
        return users.saveAndFlush(employee);
    }
    private Department createDepartment() {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        return departments.saveAndFlush(new Department("Workflow Dept " + suffix, "WD" + suffix,
                "Handles workflow test issues."));
    }
    private CivicIssue createIssue(UserAccount citizen) {
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        return issues.saveAndFlush(new CivicIssue("Workflow issue", "Description for workflow testing.", category, citizen));
    }
}
