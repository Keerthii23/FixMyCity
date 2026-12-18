package com.fixmycity.issue;
import com.fixmycity.audit.AuditAction;
import com.fixmycity.audit.AuditEventRepository;
import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.department.Department;
import com.fixmycity.department.DepartmentRepository;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IssueAssignmentControllerTest {
 @Autowired private MockMvc mockMvc;
 @Autowired private UserAccountRepository users;
 @Autowired private IssueCategoryRepository categories;
 @Autowired private DepartmentRepository departments;
 @Autowired private CivicIssueRepository issues;
 @Autowired private IssueStatusHistoryRepository history;
 @Autowired private AuditEventRepository auditEvents;
 @Autowired private NotificationRepository notifications;
 @Autowired private PasswordEncoder encoder;

 @Test
 void systemAdminAssignsAnInReviewIssueToADepartmentEmployee() throws Exception {
  UserAccount admin=createUser(UserRole.SYSTEM_ADMIN), citizen=createUser(UserRole.CITIZEN), employee=createUser(UserRole.EMPLOYEE);
  Department department=createDepartment(); employee.assignDepartment(department); employee=users.saveAndFlush(employee);
  IssueCategory category=categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
  CivicIssue issue=new CivicIssue("Unassigned road damage","A road issue awaiting assignment.",category,citizen);
  issue.changeStatus(IssueStatus.IN_REVIEW); issue=issues.saveAndFlush(issue);
  mockMvc.perform(patch("/api/v1/admin/issues/{issueId}/assignment?employeeId={employeeId}",issue.getId(),employee.getId())
    .with(jwt().jwt(token->token.subject(admin.getEmail())).authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
   .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ASSIGNED"))
   .andExpect(jsonPath("$.assignedEmployeeId").value(employee.getId()))
   .andExpect(jsonPath("$.assignedDepartmentId").value(department.getId()));
  assertEquals(1,history.countByIssueId(issue.getId()));
  assertEquals(1,auditEvents.countByActor_IdAndAction(admin.getId(),AuditAction.ISSUE_ASSIGNED));
  assertEquals(1,notifications.findAllByRecipientIdOrderByCreatedAtDesc(citizen.getId()).size());
 }

 @Test
 void issueCannotBeAssignedToAnEmployeeWithoutDepartment() throws Exception {
  UserAccount admin=createUser(UserRole.SYSTEM_ADMIN), citizen=createUser(UserRole.CITIZEN), employee=createUser(UserRole.EMPLOYEE);
  IssueCategory category=categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
  CivicIssue issue=new CivicIssue("Unassigned issue","A report without an assigned employee.",category,citizen);
  issue.changeStatus(IssueStatus.IN_REVIEW); issue=issues.saveAndFlush(issue);
  mockMvc.perform(patch("/api/v1/admin/issues/{issueId}/assignment?employeeId={employeeId}",issue.getId(),employee.getId())
    .with(jwt().jwt(token->token.subject(admin.getEmail())).authorities(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"))))
   .andExpect(status().isConflict());
 }

 @Test
 void onlySystemAdministratorsCanAssignIssues() throws Exception {
  UserAccount employee=createUser(UserRole.EMPLOYEE);
  mockMvc.perform(patch("/api/v1/admin/issues/1/assignment?employeeId=2")
    .with(jwt().jwt(token->token.subject(employee.getEmail())).authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
   .andExpect(status().isForbidden());
 }

 private Department createDepartment(){
  String suffix=String.valueOf(System.nanoTime()%1_000_000_000L);
  return departments.saveAndFlush(new Department("Assignment Dept "+suffix,"AD"+suffix,"Handles assigned civic issues."));
 }
 private UserAccount createUser(UserRole role){
  String email="issue-assignment-"+java.util.UUID.randomUUID()+"@example.test";
  return users.saveAndFlush(new UserAccount("Issue Assignment User",email,encoder.encode("Strong-Password-123!"),role));
 }
}
