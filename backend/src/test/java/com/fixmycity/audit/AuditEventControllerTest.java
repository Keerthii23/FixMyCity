package com.fixmycity.audit;

import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditEventControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private PasswordEncoder encoder;
    @Autowired private AuditEventRepository auditEvents;

    @Test
    void systemAdministratorCanReadPagedAuditEvents() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        mockMvc.perform(get("/api/v1/admin/audit-events?page=0&size=10")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void citizenCannotReadAuditEvents() throws Exception {
        UserAccount citizen = createUser(UserRole.CITIZEN);
        mockMvc.perform(get("/api/v1/admin/audit-events")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void auditPageRejectsUnboundedPageSizes() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        mockMvc.perform(get("/api/v1/admin/audit-events?size=101")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void systemAdministratorCanFilterAuditEventsByAction() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        AuditEvent createdEvent = auditEvents.saveAndFlush(new AuditEvent(admin, AuditAction.ISSUE_CREATED, "CIVIC_ISSUE", 41L,
                "Issue created.", null));
        AuditEvent loginEvent = auditEvents.saveAndFlush(new AuditEvent(admin, AuditAction.LOGIN_SUCCEEDED, "USER_ACCOUNT", admin.getId(),
                "Login succeeded.", null));

        mockMvc.perform(get("/api/v1/admin/audit-events?action=ISSUE_CREATED&page=0&size=10")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == " + createdEvent.getId() + ")]").isNotEmpty())
                .andExpect(jsonPath("$.content[?(@.id == " + loginEvent.getId() + ")]").isEmpty());
    }

    @Test
    void systemAdministratorCanCombineActorResourceAndTimeFilters() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        AuditEvent matching = auditEvents.saveAndFlush(new AuditEvent(admin, AuditAction.ISSUE_CREATED,
                "CIVIC_ISSUE", 81L, "Matching issue event.", null));
        AuditEvent differentActor = auditEvents.saveAndFlush(new AuditEvent(citizen, AuditAction.ISSUE_CREATED,
                "CIVIC_ISSUE", 82L, "Different actor event.", null));
        Instant from = Instant.now().minusSeconds(60);
        Instant to = Instant.now().plusSeconds(60);

        mockMvc.perform(get("/api/v1/admin/audit-events")
                        .param("actorId", admin.getId().toString())
                        .param("resourceType", " civic_issue ")
                        .param("occurredFrom", from.toString())
                        .param("occurredTo", to.toString())
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == " + matching.getId() + ")]").isNotEmpty())
                .andExpect(jsonPath("$.content[?(@.id == " + differentActor.getId() + ")]").isEmpty());
    }

    @Test
    void auditSearchRejectsAnInvertedTimeRange() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        mockMvc.perform(get("/api/v1/admin/audit-events")
                        .param("occurredFrom", "2026-12-19T00:00:00Z")
                        .param("occurredTo", "2026-12-18T00:00:00Z")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void auditSearchRejectsNonPositiveActorIds() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        mockMvc.perform(get("/api/v1/admin/audit-events?actorId=0")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void systemAdministratorCanReadOneAuditEventById() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        AuditEvent event = auditEvents.saveAndFlush(new AuditEvent(admin, AuditAction.ISSUE_CREATED,
                "CIVIC_ISSUE", 901L, "Issue created for detail lookup.", "request-detail-901"));

        mockMvc.perform(get("/api/v1/admin/audit-events/{eventId}", event.getId())
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(event.getId()))
                .andExpect(jsonPath("$.actorId").value(admin.getId()))
                .andExpect(jsonPath("$.action").value("ISSUE_CREATED"))
                .andExpect(jsonPath("$.resourceType").value("CIVIC_ISSUE"))
                .andExpect(jsonPath("$.resourceId").value(901))
                .andExpect(jsonPath("$.requestId").value("request-detail-901"));
    }

    @Test
    void missingAuditEventReturnsNotFound() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        mockMvc.perform(get("/api/v1/admin/audit-events/{eventId}", 99999999L)
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonSystemAdministratorsCannotReadIndividualAuditEvents() throws Exception {
        UserAccount departmentAdmin = createUser(UserRole.DEPARTMENT_ADMIN);
        mockMvc.perform(get("/api/v1/admin/audit-events/{eventId}", 1L)
                        .with(jwt().jwt(token -> token.subject(departmentAdmin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void systemAdministratorCanDownloadFilteredAuditEventsAsCsv() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        auditEvents.saveAndFlush(new AuditEvent(admin, AuditAction.ISSUE_CREATED, "CIVIC_ISSUE",
                9901L, "Exported issue, with comma.", "export-request-9901"));

        mockMvc.perform(get("/api/v1/admin/audit-events/export?action=ISSUE_CREATED&page=0&size=10")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"audit-events.csv\""))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Exported issue, with comma.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("export-request-9901")));
    }

    @Test
    void citizenCannotExportAdministrativeAuditEvents() throws Exception {
        UserAccount citizen = createUser(UserRole.CITIZEN);
        mockMvc.perform(get("/api/v1/admin/audit-events/export")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isForbidden());
    }

    private UserAccount createUser(UserRole role) {
        String email = "audit-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Audit Test User", email,
                encoder.encode("Strong-Password-123!"), role));
    }
}
