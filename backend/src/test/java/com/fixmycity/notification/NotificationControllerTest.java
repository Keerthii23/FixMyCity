package com.fixmycity.notification;

import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.department.Department;
import com.fixmycity.department.DepartmentRepository;
import com.fixmycity.issue.CivicIssue;
import com.fixmycity.issue.CivicIssueRepository;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private DepartmentRepository departments;
    @Autowired private CivicIssueRepository issues;
    @Autowired private NotificationRepository notifications;
    @Autowired private PasswordEncoder encoder;

    @Test
    void staffStatusChangeNotifiesReporterAndNotificationCanBeRead() throws Exception {
        UserAccount citizen = createUser("notify-citizen", UserRole.CITIZEN);
        UserAccount employee = createUser("notify-employee", UserRole.EMPLOYEE);
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        Department department = departments.saveAndFlush(new Department("Notification Dept " + suffix,
                "ND" + suffix, "Handles notification test issues."));
        employee.assignDepartment(department);
        users.saveAndFlush(employee);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = new CivicIssue("Broken signal", "Signal is not working.", category, citizen);
        issue.assignTo(employee);
        issue = issues.saveAndFlush(issue);

        mockMvc.perform(patch("/api/v1/issues/{id}/status", issue.getId())
                        .with(jwt().jwt(t -> t.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\",\"comment\":\"Repair work started.\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications/mine")
                        .with(jwt().jwt(t -> t.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("ISSUE_STATUS_CHANGED"))
                .andExpect(jsonPath("$[0].issueId").value(issue.getId()))
                .andExpect(jsonPath("$[0].read").value(false));

        Long id = notifications.findAllByRecipientIdOrderByCreatedAtDesc(citizen.getId()).get(0).getId();
        mockMvc.perform(patch("/api/v1/notifications/{id}/read", id)
                        .with(jwt().jwt(t -> t.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));
    }

    @Test
    void unreadCountIsScopedToAuthenticatedRecipient() throws Exception {
        UserAccount owner = createUser("notify-count-owner", UserRole.CITIZEN);
        UserAccount other = createUser("notify-count-other", UserRole.CITIZEN);
        notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL, "Unread one", "First unread."));
        Notification read = notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL, "Read notice", "Already read."));
        read.markRead();
        notifications.saveAndFlush(read);
        notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL, "Unread two", "Second unread."));
        notifications.saveAndFlush(new Notification(other, null, NotificationType.GENERAL, "Other unread", "Private unread."));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .with(jwt().jwt(t -> t.subject(owner.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));
    }

    @Test
    void userCannotMarkAnotherUsersNotificationRead() throws Exception {
        UserAccount owner = createUser("notify-owner", UserRole.CITIZEN);
        UserAccount other = createUser("notify-other", UserRole.CITIZEN);
        Notification notification = notifications.saveAndFlush(new Notification(owner, null,
                NotificationType.GENERAL, "Private notice", "Private account notice."));
        mockMvc.perform(patch("/api/v1/notifications/{id}/read", notification.getId())
                        .with(jwt().jwt(t -> t.subject(other.getEmail()))))
                .andExpect(status().isNotFound());
    }

    @Test
    void paginatedInboxReturnsOnlyCurrentUsersNotificationsAndPageMetadata() throws Exception {
        UserAccount owner = createUser("notify-page-owner", UserRole.CITIZEN);
        UserAccount other = createUser("notify-page-other", UserRole.CITIZEN);

        for (int index = 1; index <= 3; index++) {
            notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL,
                    "Notice " + index, "Notification page test " + index + "."));
        }
        notifications.saveAndFlush(new Notification(other, null, NotificationType.GENERAL,
                "Other user's notice", "This notification must not appear in the owner's inbox."));

        mockMvc.perform(get("/api/v1/notifications/mine/page?page=0&size=2")
                        .with(jwt().jwt(t -> t.subject(owner.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(2));

        mockMvc.perform(get("/api/v1/notifications/mine/page?page=1&size=2")
                        .with(jwt().jwt(t -> t.subject(owner.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.number").value(1));
    }

    @Test
    void inboxCanBeFilteredByNotificationTypeAndKeepsRecipientIsolation() throws Exception {
        UserAccount owner = createUser("notify-type-owner", UserRole.CITIZEN);
        UserAccount other = createUser("notify-type-other", UserRole.CITIZEN);
        Notification matching = notifications.saveAndFlush(new Notification(owner, null, NotificationType.ISSUE_STATUS_CHANGED, "Issue update", "Status changed."));
        notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL, "General notice", "General information."));
        notifications.saveAndFlush(new Notification(other, null, NotificationType.ISSUE_STATUS_CHANGED, "Other update", "Private status change."));
        mockMvc.perform(get("/api/v1/notifications/mine/page?type=ISSUE_STATUS_CHANGED&page=0&size=10")
                        .with(jwt().jwt(t -> t.subject(owner.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(matching.getId()))
                .andExpect(jsonPath("$.content[0].type").value("ISSUE_STATUS_CHANGED"));
    }

    @Test
    void unreadOnlyInboxFiltersReadItemsAndKeepsRecipientIsolation() throws Exception {
        UserAccount owner = createUser("notify-unread-owner", UserRole.CITIZEN);
        UserAccount other = createUser("notify-unread-other", UserRole.CITIZEN);
        Notification unreadItem = notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL, "Unread notice", "Needs attention."));
        Notification readItem = notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL, "Read notice", "Already handled."));
        readItem.markRead();
        notifications.saveAndFlush(readItem);
        notifications.saveAndFlush(new Notification(other, null, NotificationType.GENERAL, "Other unread notice", "Must remain private."));
        mockMvc.perform(get("/api/v1/notifications/mine/page?unreadOnly=true&page=0&size=10")
                        .with(jwt().jwt(t -> t.subject(owner.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(unreadItem.getId()))
                .andExpect(jsonPath("$.content[0].read").value(false))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void markAllReadUpdatesOnlyTheAuthenticatedUsersUnreadNotifications() throws Exception {
        UserAccount owner = createUser("notify-bulk-owner", UserRole.CITIZEN);
        UserAccount other = createUser("notify-bulk-other", UserRole.CITIZEN);
        notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL,
                "Owner unread one", "First unread notification."));
        Notification alreadyRead = notifications.saveAndFlush(new Notification(owner, null,
                NotificationType.GENERAL, "Owner already read", "This item must remain unchanged."));
        alreadyRead.markRead();
        notifications.saveAndFlush(alreadyRead);
        notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL,
                "Owner unread two", "Second unread notification."));
        notifications.saveAndFlush(new Notification(other, null, NotificationType.GENERAL,
                "Other unread", "Another user's notification."));

        mockMvc.perform(post("/api/v1/notifications/read-all")
                        .with(jwt().jwt(t -> t.subject(owner.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(2));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .with(jwt().jwt(t -> t.subject(owner.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .with(jwt().jwt(t -> t.subject(other.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        mockMvc.perform(post("/api/v1/notifications/read-all")
                        .with(jwt().jwt(t -> t.subject(owner.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(0));
    }

    @Test
    void unreadBreakdownIsGroupedByTypeAndScopedToAuthenticatedRecipient() throws Exception {
        UserAccount owner = createUser("notify-breakdown-owner", UserRole.CITIZEN);
        UserAccount other = createUser("notify-breakdown-other", UserRole.CITIZEN);
        notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL,
                "General unread", "General item awaiting attention."));
        notifications.saveAndFlush(new Notification(owner, null, NotificationType.ISSUE_STATUS_CHANGED,
                "Issue unread", "Issue status needs attention."));
        Notification read = notifications.saveAndFlush(new Notification(owner, null, NotificationType.GENERAL,
                "General read", "Already handled."));
        read.markRead();
        notifications.saveAndFlush(read);
        notifications.saveAndFlush(new Notification(other, null, NotificationType.GENERAL,
                "Other unread", "Must not be counted for this user."));

        mockMvc.perform(get("/api/v1/notifications/unread-count/by-type")
                        .with(jwt().jwt(token -> token.subject(owner.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadByType.GENERAL").value(1))
                .andExpect(jsonPath("$.unreadByType.ISSUE_STATUS_CHANGED").value(1));
    }

    private UserAccount createUser(String prefix, UserRole role) {
        String email = prefix + "-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Notification User", email,
                encoder.encode("Strong-Password-123!"), role));
    }
}
