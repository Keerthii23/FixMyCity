package com.fixmycity.feedback;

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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IssueFeedbackControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private CivicIssueRepository issues;
    @Autowired private IssueFeedbackRepository feedback;
    @Autowired private PasswordEncoder encoder;

    @Test
    void ownerCanRateAResolvedIssueOnce() throws Exception {
        UserAccount citizen = createCitizen();
        CivicIssue issue = createIssue(citizen, IssueStatus.RESOLVED);

        mockMvc.perform(post("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating":5,"comment":"The issue was fixed quickly."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.issueId").value(issue.getId()))
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.comment").value("The issue was fixed quickly."));

        mockMvc.perform(get("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submitted").value(true))
                .andExpect(jsonPath("$.feedback.rating").value(5));

        mockMvc.perform(post("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating":4}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void ownerCanCheckThatNoFeedbackHasBeenSubmittedYet() throws Exception {
        UserAccount citizen = createCitizen();
        CivicIssue issue = createIssue(citizen, IssueStatus.RESOLVED);
        mockMvc.perform(get("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submitted").value(false))
                .andExpect(jsonPath("$.feedback").doesNotExist());
    }

    @Test
    void anotherCitizenCannotReadFeedbackStatusForAnIssueTheyDoNotOwn() throws Exception {
        UserAccount owner = createCitizen();
        UserAccount other = createCitizen();
        CivicIssue issue = createIssue(owner, IssueStatus.RESOLVED);
        mockMvc.perform(get("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(other.getEmail()))))
                .andExpect(status().isNotFound());
    }

    @Test
    void feedbackIsRejectedBeforeResolution() throws Exception {
        UserAccount citizen = createCitizen();
        CivicIssue issue = createIssue(citizen, IssueStatus.OPEN);

        mockMvc.perform(post("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating":4}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void anotherCitizenCannotRateAnIssueTheyDoNotOwn() throws Exception {
        UserAccount owner = createCitizen();
        UserAccount other = createCitizen();
        CivicIssue issue = createIssue(owner, IssueStatus.RESOLVED);

        mockMvc.perform(post("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(other.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating":4}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void ownerCanUpdateTheirExistingFeedbackAndTimestampIsMaintained() throws Exception {
        UserAccount citizen = createCitizen();
        CivicIssue issue = createIssue(citizen, IssueStatus.RESOLVED);
        mockMvc.perform(post("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":3,\"comment\":\"Initial feedback.\"}"))
                .andExpect(status().isCreated());
        IssueFeedback before = feedback.findByIssueId(issue.getId()).orElseThrow();

        mockMvc.perform(put("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Updated after the repair was reviewed.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.comment").value("Updated after the repair was reviewed."));

        IssueFeedback updated = feedback.findByIssueId(issue.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(updated.getUpdatedAt()).isAfterOrEqualTo(before.getUpdatedAt());
        org.assertj.core.api.Assertions.assertThat(updated.getCreatedAt()).isEqualTo(before.getCreatedAt());
    }

    @Test
    void anotherCitizenCannotUpdateFeedbackForAnIssueTheyDoNotOwn() throws Exception {
        UserAccount owner = createCitizen();
        UserAccount other = createCitizen();
        CivicIssue issue = createIssue(owner, IssueStatus.RESOLVED);
        feedback.saveAndFlush(new IssueFeedback(issue, owner, 3, "Owner feedback."));
        mockMvc.perform(put("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(other.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":1,\"comment\":\"Unauthorized edit.\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void feedbackUpdateRequiresAnExistingFeedbackRecord() throws Exception {
        UserAccount citizen = createCitizen();
        CivicIssue issue = createIssue(citizen, IssueStatus.RESOLVED);
        mockMvc.perform(put("/api/v1/issues/{id}/feedback", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4}"))
                .andExpect(status().isNotFound());
    }

    private UserAccount createCitizen() {
        String email = "feedback-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Feedback Citizen", email, encoder.encode("Strong-Password-123!"), UserRole.CITIZEN));
    }

    private CivicIssue createIssue(UserAccount citizen, IssueStatus status) {
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = new CivicIssue("Resolved civic issue", "The issue was fixed.", category, citizen);
        issue.changeStatus(status);
        return issues.saveAndFlush(issue);
    }
}
