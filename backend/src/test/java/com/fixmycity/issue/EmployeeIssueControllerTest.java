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
class EmployeeIssueControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private DepartmentRepository departments;
    @Autowired private CivicIssueRepository issues;
    @Autowired private IssueStatusHistoryRepository history;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void employeeSeesOnlyIssuesAssignedToTheirAccount() throws Exception {
        Department department = createDepartment();
        UserAccount employee = createEmployee(department);
        UserAccount anotherEmployee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);

        CivicIssue assignedToEmployee = new CivicIssue("My assigned issue", "Assigned to the current employee.", category, citizen);
        assignedToEmployee.changeStatus(IssueStatus.IN_REVIEW);
        assignedToEmployee.assignTo(employee);
        issues.saveAndFlush(assignedToEmployee);

        CivicIssue assignedElsewhere = new CivicIssue("Other employee issue", "Assigned to another employee.", category, citizen);
        assignedElsewhere.changeStatus(IssueStatus.IN_REVIEW);
        assignedElsewhere.assignTo(anotherEmployee);
        issues.saveAndFlush(assignedElsewhere);

        mockMvc.perform(get("/api/v1/employee/issues/mine?page=0&size=10")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].title").value("My assigned issue"))
                .andExpect(jsonPath("$.items[0].assignedEmployeeId").value(employee.getId()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void employeeQueueCanBeFilteredByStatusAndPriority() throws Exception {
        Department department = createDepartment();
        UserAccount employee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue assigned = new CivicIssue("Assigned status filter", "Waiting for work.", category, citizen);
        assigned.assignTo(employee);
        issues.saveAndFlush(assigned);
        CivicIssue inProgress = new CivicIssue("In progress status filter", "Work is underway.", category, citizen);
        inProgress.assignTo(employee);
        inProgress.changeStatus(IssueStatus.IN_PROGRESS);
        issues.saveAndFlush(inProgress);

        mockMvc.perform(get("/api/v1/employee/issues/mine?status=IN_PROGRESS&priority=MEDIUM")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(inProgress.getId()))
                .andExpect(jsonPath("$.items[0].status").value("IN_PROGRESS"));
    }

    @Test
    void employeeQueueSearchMatchesTitleAndDescriptionWithinTheirAssignments() throws Exception {
        Department department = createDepartment();
        UserAccount employee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue matching = new CivicIssue("Unique employee search marker", "A blocked civic footpath.", category, citizen);
        matching.assignTo(employee);
        issues.saveAndFlush(matching);
        CivicIssue unrelated = new CivicIssue("Unrelated street repair", "No matching phrase.", category, citizen);
        unrelated.assignTo(employee);
        issues.saveAndFlush(unrelated);
        mockMvc.perform(get("/api/v1/employee/issues/mine").param("query", "unique employee")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(matching.getId()));
    }

    @Test
    void employeeQueueCanBeFilteredByCategory() throws Exception {
        Department department = createDepartment();
        UserAccount employee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        var activeCategories = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc();
        IssueCategory selected = activeCategories.get(0);
        IssueCategory other = activeCategories.stream().filter(value -> !value.getId().equals(selected.getId()))
                .findFirst().orElseThrow();
        CivicIssue matching = new CivicIssue("Selected category issue", "Matches category filter.", selected, citizen);
        matching.assignTo(employee);
        issues.saveAndFlush(matching);
        CivicIssue excluded = new CivicIssue("Other category issue", "Must be excluded.", other, citizen);
        excluded.assignTo(employee);
        issues.saveAndFlush(excluded);

        mockMvc.perform(get("/api/v1/employee/issues/mine").param("categoryId", selected.getId().toString())
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(matching.getId()))
                .andExpect(jsonPath("$.items[0].categoryId").value(selected.getId()));
    }

    @Test
    void citizenCannotAccessEmployeeIssueQueue() throws Exception {
        UserAccount citizen = createUser(UserRole.CITIZEN);
        mockMvc.perform(get("/api/v1/employee/issues/mine")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeQueueRejectsUnboundedPageSizes() throws Exception {
        UserAccount employee = createEmployee(createDepartment());
        mockMvc.perform(get("/api/v1/employee/issues/mine?size=500")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isBadRequest());
    }


    @Test
    void employeeCanReadHistoryForTheirAssignedIssue() throws Exception {
        Department department = createDepartment();
        UserAccount employee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = new CivicIssue("History visible to assignee", "Assigned issue history.", category, citizen);
        issue.changeStatus(IssueStatus.IN_REVIEW);
        issue.assignTo(employee);
        issue = issues.saveAndFlush(issue);
        history.saveAndFlush(new IssueStatusHistory(issue, employee, IssueStatus.IN_REVIEW,
                IssueStatus.ASSIGNED, "Work assigned to employee."));

        mockMvc.perform(get("/api/v1/employee/issues/" + issue.getId() + "/history")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].previousStatus").value("IN_REVIEW"))
                .andExpect(jsonPath("$[0].newStatus").value("ASSIGNED"))
                .andExpect(jsonPath("$[0].comment").value("Work assigned to employee."));
    }

    @Test
    void employeeCannotReadHistoryForAnotherEmployeesIssue() throws Exception {
        Department department = createDepartment();
        UserAccount employee = createEmployee(department);
        UserAccount otherEmployee = createEmployee(department);
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = new CivicIssue("Private assignment history", "Belongs to another employee.", category, citizen);
        issue.changeStatus(IssueStatus.IN_REVIEW);
        issue.assignTo(otherEmployee);
        issue = issues.saveAndFlush(issue);

        mockMvc.perform(get("/api/v1/employee/issues/" + issue.getId() + "/history")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isNotFound());
    }


    @Test
    void employeeQueueCanPrioritizeUrgentIssuesWhenRequested() throws Exception {
        UserAccount employee = createEmployee(createDepartment());
        UserAccount citizen = createUser(UserRole.CITIZEN);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue olderMedium = new CivicIssue("Older medium priority", "Normal urgency.", category, citizen);
        olderMedium.assignTo(employee);
        olderMedium = issues.saveAndFlush(olderMedium);
        CivicIssue newerUrgent = new CivicIssue("Newer urgent priority", "Needs immediate attention.", category, citizen);
        newerUrgent.assignTo(employee);
        newerUrgent = issues.saveAndFlush(newerUrgent);
        jdbcTemplate.update("update civic_issues set priority = 'URGENT' where id = ?", newerUrgent.getId());
        mockMvc.perform(get("/api/v1/employee/issues/mine?priorityFirst=true&page=0&size=10")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(newerUrgent.getId()))
                .andExpect(jsonPath("$.items[0].priority").value("URGENT"))
                .andExpect(jsonPath("$.items[1].id").value(olderMedium.getId()));
    }

    @Test
    void employeeQueueCanSortOldestIssuesFirst() throws Exception {
        Department department = createDepartment();
        UserAccount employee = createEmployee(department);
        
        UserAccount employee = employee;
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

        mockMvc.perform(get("/api/v1/employee/issues/mine?oldestFirst=true")
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(older.getId()))
                .andExpect(jsonPath("$.items[1].id").value(newer.getId()));
    }

    private Department createDepartment() {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        return departments.saveAndFlush(new Department("Employee Queue " + suffix, "EQ" + suffix,
                "Department for employee queue tests."));
    }
    private UserAccount createEmployee(Department department) {
        UserAccount employee = createUser(UserRole.EMPLOYEE);
        employee.assignDepartment(department);
        return users.saveAndFlush(employee);
    }
    private UserAccount createUser(UserRole role) {
        String email = "employee-queue-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Employee Queue User", email,
                encoder.encode("Strong-Password-123!"), role));
    }
}
