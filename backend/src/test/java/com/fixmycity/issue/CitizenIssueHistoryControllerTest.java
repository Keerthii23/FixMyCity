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

    @Test
    void citizenCanReadAChronologicalPaginatedTimeline() throws Exception {
        UserAccount citizen = createCitizen("timeline-page");
        IssueCategory category = categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issueRepository.saveAndFlush(
                new CivicIssue("Paginated timeline", "Several status changes.", category, citizen));
        historyRepository.saveAndFlush(new IssueStatusHistory(issue, citizen, IssueStatus.OPEN,
                IssueStatus.IN_REVIEW, "First event"));
        historyRepository.saveAndFlush(new IssueStatusHistory(issue, citizen, IssueStatus.IN_REVIEW,
                IssueStatus.ASSIGNED, "Second event"));
        historyRepository.saveAndFlush(new IssueStatusHistory(issue, citizen, IssueStatus.ASSIGNED,
                IssueStatus.IN_PROGRESS, "Third event"));

        mockMvc.perform(get("/api/v1/issues/{issueId}/history/page?page=0&size=2", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].comment").value("First event"))
                .andExpect(jsonPath("$.items[1].comment").value("Second event"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/v1/issues/{issueId}/history/page?page=1&size=2", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].comment").value("Third event"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void paginatedTimelineRejectsInvalidPageAndSize() throws Exception {
        UserAccount citizen = createCitizen("timeline-page-validation");
        IssueCategory category = categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issueRepository.saveAndFlush(
                new CivicIssue("Timeline validation", "Check pagination bounds.", category, citizen));

        mockMvc.perform(get("/api/v1/issues/{issueId}/history/page?page=-1", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/issues/{issueId}/history/page?size=101", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void citizenCannotReadAnotherUsersPaginatedTimeline() throws Exception {
        UserAccount owner = createCitizen("timeline-page-owner");
        UserAccount other = createCitizen("timeline-page-other");
        IssueCategory category = categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issueRepository.saveAndFlush(
                new CivicIssue("Private paginated timeline", "Belongs to another citizen.", category, owner));

        mockMvc.perform(get("/api/v1/issues/{issueId}/history/page", issue.getId())
                        .with(jwt().jwt(token -> token.subject(other.getEmail()))))
                .andExpect(status().isNotFound());
    }

    @Test
    void paginatedTimelineCanBeFilteredByTargetStatus() throws Exception {
        UserAccount citizen = createCitizen("timeline-status-filter");
        IssueCategory category = categoryRepository.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issueRepository.saveAndFlush(
                new CivicIssue("Filtered timeline", "Filter by target status.", category, citizen));
        historyRepository.saveAndFlush(new IssueStatusHistory(issue, citizen, IssueStatus.OPEN,
                IssueStatus.IN_REVIEW, "Review started."));
        historyRepository.saveAndFlush(new IssueStatusHistory(issue, citizen, IssueStatus.IN_REVIEW,
                IssueStatus.ASSIGNED, "Assigned to a team."));
        historyRepository.saveAndFlush(new IssueStatusHistory(issue, citizen, IssueStatus.ASSIGNED,
                IssueStatus.IN_PROGRESS, "Work started."));

        mockMvc.perform(get("/api/v1/issues/{issueId}/history/page?newStatus=ASSIGNED", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].newStatus").value("ASSIGNED"))
                .andExpect(jsonPath("$.items[0].comment").value("Assigned to a team."))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    private UserAccount createCitizen(String prefix) {
        String email = prefix + "-" + java.util.UUID.randomUUID() + "@example.test";
        return userRepository.saveAndFlush(new UserAccount(
                "History Citizen", email, passwordEncoder.encode("Strong-Password-123!"), UserRole.CITIZEN
        ));
    }
}
