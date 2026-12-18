package com.fixmycity.notification;

import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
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
    @Autowired private CivicIssueRepository issues;
    @Autowired private NotificationRepository notifications;
    @Autowired private PasswordEncoder encoder;

    @Test
    void staffStatusChangeCreatesNotificationForIssueReporterAndCanBeMarkedRead() throws Exception {
        UserAccount citizen = createUser("notification-citizen", UserRole.CITIZEN);
        UserAccount employee = createUser("notification-employee", UserRole.EMPLOYEE);
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issues.saveAndFlush(new CivicIssue("Broken traffic signal", "Signal is not working.", category, citizen));

        mockMvc.perform(patch("/api/v1/issues/{id}/status", issue.getId())
                        .with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_REVIEW","comment":"Review started."}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications/mine")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("ISSUE_STATUS_CHANGED"))
                .andExpect(jsonPath("$[0].issueId").value(issue.getId()))
                .andExpect(jsonPath("$[0].read").value(false));

        Long notificationId = notifications.findAllByRecipientIdOrderByCreatedAtDesc(citizen.getId()).get(0).getId();
        mockMvc.perform(patch("/api/v1/notifications/{id}/read", notificationId)
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));
    }

    @Test
    void citizenCannotMarkAnotherUsersNotificationAsRead() throws Exception {
        UserAccount owner = createUser("notification-owner", UserRole.CITIZEN);
        UserAccount other = createUser("notification-other", UserRole.CITIZEN);
        Notification notification = notifications.saveAndFlush(new Notification(
                owner, null, NotificationType.GENERAL, "Account notice", "A private account notification."
        ));

        mockMvc.perform(patch("/api/v1/notifications/{id}/read", notification.getId())
                        .with(jwt().jwt(token -> token.subject(other.getEmail()))))
                .andExpect(status().isNotFound());
    }

    private UserAccount createUser(String prefix, UserRole role) {
        String email = prefix + "-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Notification User", email, encoder.encode("Strong-Password-123!"), role));
    }
}
