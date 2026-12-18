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
import static org.springframework.security.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmployeeDepartmentControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private DepartmentRepository departments;
    @Autowired private AuditEventRepository auditEvents;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void systemAdminCanAssignEmployeeAndAssignmentIsAudited() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        UserAccount employee = createUser(UserRole.EMPLOYEE);
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        Department department = departments.saveAndFlush(new Department("Public Works " + suffix,
                "PW" + suffix, "Maintains public works infrastructure."));

        mockMvc.perform(patch("/api/v1/admin/employees/{employeeId}/department", employee.getId())
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"departmentId\":" + department.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value(employee.getId()))
                .andExpect(jsonPath("$.departmentId").value(department.getId()))
                .andExpect(jsonPath("$.departmentCode").value(department.getCode()));

        assertTrue(users.existsByIdAndDepartment_Id(employee.getId(), department.getId()));
        assertEquals(1, auditEvents.countByActor_IdAndAction(admin.getId(),
                AuditAction.EMPLOYEE_ASSIGNED_TO_DEPARTMENT));
    }

    @Test
    void citizenAccountCannotBeAssignedAsAnEmployee() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        Department department = departments.saveAndFlush(new Department("Citizen Test " + suffix,
                "CT" + suffix, "Test department."));

        mockMvc.perform(patch("/api/v1/admin/employees/{employeeId}/department", citizen.getId())
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"departmentId\":" + department.getId() + "}"))
                .andExpect(status().isConflict());
    }

    private UserAccount createUser(UserRole role) {
        String email = "employee-assignment-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Assignment Test User", email,
                passwordEncoder.encode("Strong-Password-123!"), role));
    }
}
