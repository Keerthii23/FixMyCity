package com.fixmycity.integration;

import com.fixmycity.audit.AuditAction;
import com.fixmycity.audit.AuditEventRepository;
import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.department.Department;
import com.fixmycity.department.DepartmentRepository;
import com.fixmycity.issue.CivicIssueRepository;
import com.fixmycity.issue.IssueStatusHistoryRepository;
import com.fixmycity.notification.NotificationRepository;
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
import org.springframework.test.web.servlet.MvcResult;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CivicIssueLifecycleIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private DepartmentRepository departments;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private CivicIssueRepository issues;
    @Autowired private IssueStatusHistoryRepository statusHistory;
    @Autowired private NotificationRepository notifications;
    @Autowired private AuditEventRepository auditEvents;
    @Autowired private PasswordEncoder encoder;

    @Test
    void citizenReportMovesThroughAssignmentResolutionFeedbackAndNotifications() throws Exception {
        UserAccount citizen = createUser(UserRole.CITIZEN);
        UserAccount administrator = createUser(UserRole.SYSTEM_ADMIN);
        Department department = createDepartment();
        UserAccount employee = createUser(UserRole.EMPLOYEE);
        employee.assignDepartment(department);
        users.saveAndFlush(employee);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);

        MvcResult created = mockMvc.perform(post("/api/v1/issues")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Blocked pedestrian crossing",
                                  "description": "Construction material is blocking the pedestrian crossing.",
                                  "categoryId": %d
                                }
                                """.formatted(category.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        Number issueNumber = com.jayway.jsonpath.JsonPath.read(
                created.getResponse().getContentAsString(), "$.id");
        Long issueId = issueNumber.longValue();

        mockMvc.perform(patch("/api/v1/issues/{issueId}/status", issueId)
                        .with(jwt().jwt(token -> token.subject(administrator.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_REVIEW\",\"comment\":\"Reviewed by the control room.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));

        mockMvc.perform(patch("/api/v1/admin/issues/{issueId}/assignment?employeeId={employeeId}", issueId, employee.getId())
                        .with(jwt().jwt(token -> token.subject(administrator.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedEmployeeId").value(employee.getId()))
                .andExpect(jsonPath("$.assignedDepartmentId").value(department.getId()));

        mockMvc.perform(patch("/api/v1/issues/{issueId}/status", issueId)
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\",\"comment\":\"Repair work has started.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/v1/issues/{issueId}/status", issueId)
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"comment\":\"The crossing is clear and safe.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(post("/api/v1/issues/{issueId}/feedback", issueId)
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"The issue was resolved effectively.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));

        mockMvc.perform(get("/api/v1/notifications/mine")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        assertEquals(4, statusHistory.countByIssueId(issueId));
        assertEquals(1, auditEvents.countByActor_IdAndAction(citizen.getId(), AuditAction.ISSUE_CREATED));
        assertEquals(1, auditEvents.countByActor_IdAndAction(administrator.getId(), AuditAction.ISSUE_ASSIGNED));
        assertEquals(4, notifications.findAllByRecipientIdOrderByCreatedAtDesc(citizen.getId()).size());
        assertEquals("RESOLVED", issues.findById(issueId).orElseThrow().getStatus().name());
    }

    private UserAccount createUser(UserRole role) {
        String email = "lifecycle-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Lifecycle User", email,
                encoder.encode("Strong-Password-123!"), role));
    }

    private Department createDepartment() {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        return departments.saveAndFlush(new Department("Lifecycle Department " + suffix,
                "LC" + suffix, "Department for end-to-end lifecycle verification."));
    }
}
