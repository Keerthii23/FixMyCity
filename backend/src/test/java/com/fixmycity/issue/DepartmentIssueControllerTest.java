package com.fixmycity.issue;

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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DepartmentIssueControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private DepartmentRepository departments;
    @Autowired private CivicIssueRepository issues;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void departmentAdminSeesOnlyIssuesAssignedToTheirDepartment() throws Exception {
        Department ownDepartment = createDepartment();
        Department otherDepartment = createDepartment();
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        admin.assignDepartment(ownDepartment);
        users.saveAndFlush(admin);
        UserAccount ownEmployee = createEmployee(ownDepartment);
        UserAccount otherEmployee = createEmployee(otherDepartment);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);

        CivicIssue ownIssue = new CivicIssue("Department queue issue", "Assigned to this department.", category, citizen);
        ownIssue.assignTo(ownEmployee);
        issues.saveAndFlush(ownIssue);
        CivicIssue otherIssue = new CivicIssue("Other queue issue", "Assigned to another department.", category, citizen);
        otherIssue.assignTo(otherEmployee);
        issues.saveAndFlush(otherIssue);

        mockMvc.perform(get("/api/v1/department/issues/mine?page=0&size=10")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Department queue issue"))
                .andExpect(jsonPath("$.items[0].assignedDepartmentId").value(ownDepartment.getId()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void departmentQueueCanBeFilteredByStatusAndPriority() throws Exception {
        Department department = createDepartment();
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        admin.assignDepartment(department);
        users.saveAndFlush(admin);
        UserAccount employee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue assigned = new CivicIssue("Assigned filter target", "Still awaiting work.", category, citizen);
        assigned.assignTo(employee);
        issues.saveAndFlush(assigned);
        CivicIssue inProgress = new CivicIssue("In progress filter target", "Work has started.", category, citizen);
        inProgress.assignTo(employee);
        inProgress.changeStatus(IssueStatus.IN_PROGRESS);
        issues.saveAndFlush(inProgress);

        mockMvc.perform(get("/api/v1/department/issues/mine?status=ASSIGNED&priority=MEDIUM")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(assigned.getId()))
                .andExpect(jsonPath("$.items[0].status").value("ASSIGNED"));
    }

    @Test
    void departmentQueueSearchMatchesTitleAndDescriptionWithinItsDepartment() throws Exception {
        Department department = createDepartment();
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        admin.assignDepartment(department);
        users.saveAndFlush(admin);
        UserAccount employee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue matching = new CivicIssue("Unique queue search marker", "A blocked civic footpath.", category, citizen);
        matching.assignTo(employee);
        issues.saveAndFlush(matching);
        CivicIssue unrelated = new CivicIssue("Unrelated street repair", "No matching phrase.", category, citizen);
        unrelated.assignTo(employee);
        issues.saveAndFlush(unrelated);
        mockMvc.perform(get("/api/v1/department/issues/mine").param("query", "unique queue")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(matching.getId()));
    }

    @Test
    void departmentQueueCanBeFilteredByCategoryWithoutCrossDepartmentLeakage() throws Exception {
        Department department = createDepartment();
        Department otherDepartment = createDepartment();
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        admin.assignDepartment(department);
        users.saveAndFlush(admin);
        UserAccount employee = createEmployee(department);
        UserAccount otherEmployee = createEmployee(otherDepartment);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        var activeCategories = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc();
        IssueCategory selected = activeCategories.get(0);
        IssueCategory otherCategory = activeCategories.stream().filter(value -> !value.getId().equals(selected.getId()))
                .findFirst().orElseThrow();
        CivicIssue matching = new CivicIssue("Department selected category", "In scoped department.", selected, citizen);
        matching.assignTo(employee);
        issues.saveAndFlush(matching);
        CivicIssue wrongCategory = new CivicIssue("Department other category", "Wrong category.", otherCategory, citizen);
        wrongCategory.assignTo(employee);
        issues.saveAndFlush(wrongCategory);
        CivicIssue wrongDepartment = new CivicIssue("Other department same category", "Must remain private.", selected, citizen);
        wrongDepartment.assignTo(otherEmployee);
        issues.saveAndFlush(wrongDepartment);

        mockMvc.perform(get("/api/v1/department/issues/mine").param("categoryId", selected.getId().toString())
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(matching.getId()))
                .andExpect(jsonPath("$.items[0].categoryId").value(selected.getId()));
    }

    @Test
    void departmentAdminWithoutDepartmentReceivesEmptyQueue() throws Exception {
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        mockMvc.perform(get("/api/v1/department/issues/mine")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void employeeCannotAccessDepartmentWideQueue() throws Exception {
        UserAccount employee = createEmployee(createDepartment());
        mockMvc.perform(get("/api/v1/department/issues/mine")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void departmentQueueCanPrioritizeUrgentIssuesWhenRequested() throws Exception {
        Department department = createDepartment();
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        admin.assignDepartment(department);
        users.saveAndFlush(admin);
        UserAccount employee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue olderMedium = new CivicIssue("Older medium priority", "Normal urgency.", category, citizen);
        olderMedium.assignTo(employee);
        olderMedium = issues.saveAndFlush(olderMedium);
        CivicIssue newerUrgent = new CivicIssue("Newer urgent priority", "Needs immediate attention.", category, citizen);
        newerUrgent.assignTo(employee);
        newerUrgent = issues.saveAndFlush(newerUrgent);
        jdbcTemplate.update("update civic_issues set priority = 'URGENT' where id = ?", newerUrgent.getId());
        mockMvc.perform(get("/api/v1/department/issues/mine?priorityFirst=true&page=0&size=10")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(newerUrgent.getId()))
                .andExpect(jsonPath("$.items[0].priority").value("URGENT"))
                .andExpect(jsonPath("$.items[1].id").value(olderMedium.getId()));
    }

    @Test
    void departmentQueueCanSortOldestIssuesFirst() throws Exception {
        Department department = createDepartment();
        UserAccount admin = createUser(UserRole.DEPARTMENT_ADMIN);
        admin.assignDepartment(department); users.saveAndFlush(admin);
        UserAccount employee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue older = new CivicIssue("Older queue report", "Submitted earlier.", category, citizen);
        older.assignTo(employee);
        older = issues.saveAndFlush(older);
        jdbcTemplate.update("update civic_issues set created_at = ? where id = ?",
                java.sql.Timestamp.from(java.time.Instant.parse("2026-12-17T10:00:00Z")), older.getId());
        CivicIssue newer = new CivicIssue("Newer queue report", "Submitted later.", category, citizen);
        newer.assignTo(employee);
        newer = issues.saveAndFlush(newer);

        mockMvc.perform(get("/api/v1/department/issues/mine?oldestFirst=true")
                        .with(jwt().jwt(token -> token.subject(admin.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DEPARTMENT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(older.getId()))
                .andExpect(jsonPath("$.items[1].id").value(newer.getId()));
    }

    private Department createDepartment() {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        return departments.saveAndFlush(new Department("Dept Queue " + suffix, "DQ" + suffix,
                "Department issue queue tests."));
    }
    private UserAccount createEmployee(Department department) {
        UserAccount employee = createUser(UserRole.EMPLOYEE);
        employee.assignDepartment(department);
        return users.saveAndFlush(employee);
    }
    private UserAccount createUser(UserRole role) {
        String email = "department-queue-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Department Queue User", email,
                encoder.encode("Strong-Password-123!"), role));
    }
}
