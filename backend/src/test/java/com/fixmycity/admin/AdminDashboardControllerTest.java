package com.fixmycity.admin;

import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.department.Department;
import com.fixmycity.department.DepartmentRepository;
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
    @Autowired private DepartmentRepository departments;
    @Autowired private CivicIssueRepository issues;
    @Autowired private PasswordEncoder encoder;

    @Test
    void systemAdminCanViewSystemWideAggregatedCounts() throws Exception {
        UserAccount admin = createUser(UserRole.SYSTEM_ADMIN);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        issues.saveAndFlush(new CivicIssue("Dashboard open issue", "An issue for dashboard metrics.", category, citizen));

        mockMvc.perform(get("/api/v1/admin/dashboard/overview")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIssues").isNumber())
                .andExpect(jsonPath("$.totalAccounts").isNumber())
                .andExpect(jsonPath("$.accountsByRole.SYSTEM_ADMIN").isNumber())
                .andExpect(jsonPath("$.accountsByRole.CITIZEN").isNumber())
                .andExpect(jsonPath("$.issuesByStatus.OPEN").isNumber())
                .andExpect(jsonPath("$.scope").value("SYSTEM_WIDE"))
                .andExpect(jsonPath("$.generatedAt").exists());
    }

    @Test
    void departmentAdminSeesOnlyTheirDepartmentsAssignedIssuesAndAccounts() throws Exception {
        Department ownDepartment = createDepartment();
        Department otherDepartment = createDepartment();
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        admin.assignDepartment(ownDepartment);
        users.saveAndFlush(admin);
        UserAccount ownEmployee = createEmployee(ownDepartment);
        UserAccount otherEmployee = createEmployee(otherDepartment);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);

        CivicIssue ownIssue = new CivicIssue("Own department issue", "Assigned to this department.", category, citizen);
        ownIssue.assignTo(ownEmployee);
        issues.saveAndFlush(ownIssue);
        CivicIssue otherIssue = new CivicIssue("Other department issue", "Assigned elsewhere.", category, citizen);
        otherIssue.assignTo(otherEmployee);
        issues.saveAndFlush(otherIssue);

        mockMvc.perform(get("/api/v1/admin/dashboard/overview")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIssues").value(1))
                .andExpect(jsonPath("$.totalAccounts").value(2))
                .andExpect(jsonPath("$.accountsByRole.DEPARTMENT_ADMIN").value(1))
                .andExpect(jsonPath("$.accountsByRole.EMPLOYEE").value(1))
                .andExpect(jsonPath("$.issuesByStatus.ASSIGNED").value(1))
                .andExpect(jsonPath("$.scope").value("DEPARTMENT"))
                .andExpect(jsonPath("$.departmentId").value(ownDepartment.getId()))
                .andExpect(jsonPath("$.departmentName").value(ownDepartment.getName()));
    }

    @Test
    void departmentCategoryBreakdownIncludesOnlyItsAssignedIssues() throws Exception {
        Department ownDepartment = createDepartment();
        Department otherDepartment = createDepartment();
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        admin.assignDepartment(ownDepartment);
        users.saveAndFlush(admin);
        UserAccount ownEmployee = createEmployee(ownDepartment);
        UserAccount otherEmployee = createEmployee(otherDepartment);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue ownIssue = new CivicIssue("Category breakdown own", "In this department.", category, citizen);
        ownIssue.assignTo(ownEmployee);
        issues.saveAndFlush(ownIssue);
        CivicIssue otherIssue = new CivicIssue("Category breakdown other", "In another department.", category, citizen);
        otherIssue.assignTo(otherEmployee);
        issues.saveAndFlush(otherIssue);

        mockMvc.perform(get("/api/v1/admin/dashboard/category-breakdown")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoryName").value(category.getName()))
                .andExpect(jsonPath("$[0].issueCount").value(1));
    }

    @Test
    void departmentAdminWithoutDepartmentReceivesAnEmptyScopedOverview() throws Exception {
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        mockMvc.perform(get("/api/v1/admin/dashboard/overview")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIssues").value(0))
                .andExpect(jsonPath("$.totalAccounts").value(0))
                .andExpect(jsonPath("$.accountsByRole.CITIZEN").value(0))
                .andExpect(jsonPath("$.scope").value("DEPARTMENT_UNASSIGNED"));
    }

    @Test
    void citizensCannotAccessAdministrativeDashboard() throws Exception {
        UserAccount citizen = createUser(UserRole.CITIZEN);
        mockMvc.perform(get("/api/v1/admin/dashboard/overview")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/dashboard/category-breakdown")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isForbidden());
    }

    private Department createDepartment() {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        return departments.saveAndFlush(new Department("Dashboard Dept " + suffix, "DB" + suffix,
                "Department for dashboard tests."));
    }
    private UserAccount createEmployee(Department department) {
        UserAccount employee = createUser(UserRole.EMPLOYEE);
        employee.assignDepartment(department);
        return users.saveAndFlush(employee);
    }
    private UserAccount createUser(UserRole role) {
        String email = "dashboard-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Dashboard User", email,
                encoder.encode("Strong-Password-123!"), role));
    }
}
