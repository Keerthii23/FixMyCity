package com.fixmycity.department;

import com.fixmycity.audit.AuditAction;
import com.fixmycity.audit.AuditEventRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DepartmentControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private DepartmentRepository departments;
    @Autowired private AuditEventRepository auditEvents;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void systemAdminCanCreateDepartmentAndCreationIsAudited() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        String code = "R" + suffix;
        String name = "Roads " + suffix;

        mockMvc.perform(post("/api/v1/admin/departments")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","code":"%s","description":"Maintains public roads and bridges."}
                                """.formatted(name, code.toLowerCase())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.active").value(true));

        assertTrue(departments.existsByNameIgnoreCaseOrCodeIgnoreCase(name, code));
        assertEquals(1, auditEvents.countByActor_IdAndAction(admin.getId(), AuditAction.DEPARTMENT_CREATED));
    }

    @Test
    void duplicateDepartmentCodeIsRejected() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        String code = "D" + suffix;
        String first = """
                {"name":"Department %s","code":"%s","description":"A test department."}
                """.formatted(suffix, code);

        mockMvc.perform(post("/api/v1/admin/departments")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(first))
                .andExpect(status().isCreated());

        String duplicate = """
                {"name":"Another %s","code":"%s","description":"A duplicate code."}
                """.formatted(suffix, code.toLowerCase());
        mockMvc.perform(post("/api/v1/admin/departments")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(duplicate))
                .andExpect(status().isConflict());
    }

    @Test
    void employeeCannotManageDepartments() throws Exception {
        UserAccount employee = createUser(UserRole.EMPLOYEE);
        mockMvc.perform(get("/api/v1/admin/departments")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidDepartmentPayloadIsRejected() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        mockMvc.perform(post("/api/v1/admin/departments")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" ","code":"x","description":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    private UserAccount createUser(UserRole role) {
        String email = "department-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Department Test User", email,
                passwordEncoder.encode("Strong-Password-123!"), role));
    }
}
