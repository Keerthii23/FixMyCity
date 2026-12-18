package com.fixmycity.issue;

import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
class CitizenIssueHistoryControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository userRepository;
    @Autowired private IssueCategoryRepository categoryRepository;
    @Autowired private CivicIssueRepository issueRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void citizenCanListOnlyTheirOwnIssues() throws Exception {
        UserAccount first = createCitizen("first");
        UserAccount second = createCitizen("second");
        IssueCategory category = categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        issueRepository.saveAndFlush(new CivicIssue("First citizen issue", "First description", category, first));
        issueRepository.saveAndFlush(new CivicIssue("Second citizen issue", "Second description", category, second));

        mockMvc.perform(get("/api/v1/issues/mine")
                        .with(jwt().jwt(token -> token.subject(first.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("First citizen issue"));
    }

    @Test
    void citizenCannotReadAnotherUsersIssue() throws Exception {
        UserAccount owner = createCitizen("owner");
        UserAccount other = createCitizen("other");
        IssueCategory category = categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issueRepository.saveAndFlush(
                new CivicIssue("Private citizen issue", "Private description", category, owner)
        );

        mockMvc.perform(get("/api/v1/issues/{issueId}", issue.getId())
                        .with(jwt().jwt(token -> token.subject(other.getEmail()))))
                .andExpect(status().isNotFound());
    }

    @Test
    void citizenCanReadChronologicalStatusHistoryForTheirIssue() throws Exception {
        UserAccount citizen = createCitizen("timeline");
        IssueCategory category = categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issueRepository.saveAndFlush(
                new CivicIssue("Timeline issue", "Issue with a status update.", category, citizen));
        issue.changeStatus(IssueStatus.IN_REVIEW);
        issueRepository.saveAndFlush(issue);
        IssueStatusHistory history = new IssueStatusHistory(issue, citizen, IssueStatus.OPEN,
                IssueStatus.IN_REVIEW, "Initial review started");
        historyRepository.saveAndFlush(history);

        mockMvc.perform(get("/api/v1/issues/{issueId}/history", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].previousStatus").value("OPEN"))
                .andExpect(jsonPath("$[0].newStatus").value("IN_REVIEW"))
                .andExpect(jsonPath("$[0].comment").value("Initial review started"))
                .andExpect(jsonPath("$[0].changedByName").value(citizen.getFullName()));
    }

    @Test
    void citizenReceivesEmptyTimelineWhenIssueHasNoStatusChanges() throws Exception {
        UserAccount citizen = createCitizen("timeline-empty");
        IssueCategory category = categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issueRepository.saveAndFlush(
                new CivicIssue("New issue timeline", "No status updates yet.", category, citizen));

        mockMvc.perform(get("/api/v1/issues/{issueId}/history", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void citizenCannotReadAnotherUsersIssueStatusHistory() throws Exception {
        UserAccount owner = createCitizen("timeline-owner");
        UserAccount other = createCitizen("timeline-other");
        IssueCategory category = categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issueRepository.saveAndFlush(
                new CivicIssue("Private timeline", "Private status history.", category, owner));

        mockMvc.perform(get("/api/v1/issues/{issueId}/history", issue.getId())
                        .with(jwt().jwt(token -> token.subject(other.getEmail()))))
                .andExpect(status().isNotFound());
    }

    @Autowired private IssueStatusHistoryRepository historyRepository;

    private UserAccount createCitizen(String prefix) {
        String email = prefix + "-" + java.util.UUID.randomUUID() + "@example.test";
        return userRepository.saveAndFlush(new UserAccount(
                "History Citizen", email, passwordEncoder.encode("Strong-Password-123!"), UserRole.CITIZEN
        ));
    }
}
