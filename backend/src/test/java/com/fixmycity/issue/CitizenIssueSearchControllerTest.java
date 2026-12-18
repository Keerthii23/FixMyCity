package com.fixmycity.issue;

import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.user.UserAccount;
import java.time.Instant;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CitizenIssueSearchControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private CivicIssueRepository issues;
    @Autowired private PasswordEncoder encoder;

    @Test
    void paginatesOnlyTheAuthenticatedCitizensIssues() throws Exception {
        UserAccount citizen = createCitizen("page-owner");
        UserAccount other = createCitizen("page-other");
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        issues.saveAndFlush(new CivicIssue("First report", "Description for the first report.", category, citizen));
        issues.saveAndFlush(new CivicIssue("Second report", "Description for the second report.", category, citizen));
        issues.saveAndFlush(new CivicIssue("Other report", "This report belongs to someone else.", category, other));

        mockMvc.perform(get("/api/v1/issues/mine/search?page=0&size=1")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1));
    }

    @Test
    void searchesIssueTitlesAndDescriptionsWithoutExposingOtherCitizensReports() throws Exception {
        UserAccount citizen = createCitizen("keyword-owner");
        UserAccount other = createCitizen("keyword-other");
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue matchingTitle = issues.saveAndFlush(new CivicIssue("Unique pothole marker", "Road damage near the crossing.", category, citizen));
        issues.saveAndFlush(new CivicIssue("Drainage report", "An unrelated blocked drain.", category, citizen));
        issues.saveAndFlush(new CivicIssue("Unique pothole marker", "A different citizen report.", category, other));

        mockMvc.perform(get("/api/v1/issues/mine/search").param("query", "UNIQUE POTHOLE")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(matchingTitle.getId()));
    }

    @Test
    void rejectsCitizenSearchTextOutsideTheSupportedLength() throws Exception {
        UserAccount citizen = createCitizen("keyword-invalid");
        mockMvc.perform(get("/api/v1/issues/mine/search").param("query", "ab")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void filtersIssuesByStatusAndCategory() throws Exception {
        UserAccount citizen = createCitizen("filter-owner");
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        issues.saveAndFlush(new CivicIssue("Open report", "An open report for filtering.", category, citizen));

        mockMvc.perform(get("/api/v1/issues/mine/search?status=OPEN&categoryId=" + category.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].status").value("OPEN"));
    }

    @Test
    void similarIssueSuggestionsReturnOnlySafeFieldsForMatchingOpenReports() throws Exception {
        UserAccount citizen = createCitizen("similar-search");
        UserAccount other = createCitizen("similar-owner");
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue matching = issues.saveAndFlush(new CivicIssue("Unique Beacon Marker", "A unique beacon marker is damaged near the crossing.", category, other));
        issues.saveAndFlush(new CivicIssue("Unrelated Drain Marker", "An unrelated drainage marker.", category, other));
        mockMvc.perform(get("/api/v1/issues/similar").param("categoryId", category.getId().toString()).param("query", "unique beacon")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(matching.getId()))
                .andExpect(jsonPath("$[0].title").value("Unique Beacon Marker"))
                .andExpect(jsonPath("$[0].description").doesNotExist())
                .andExpect(jsonPath("$[0].reporterId").doesNotExist());
    }

    @Test
    void similarIssueSuggestionsRequireMeaningfulSearchText() throws Exception {
        UserAccount citizen = createCitizen("similar-short");
        mockMvc.perform(get("/api/v1/issues/similar?categoryId=1&query=ab")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void citizenCanAddFollowUpCommentWithoutChangingIssueStatus() throws Exception {
        UserAccount citizen = createCitizen("follow-up-owner");
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issues.saveAndFlush(new CivicIssue("Follow-up report", "A report awaiting review.", category, citizen));

        mockMvc.perform(post("/api/v1/issues/" + issue.getId() + "/comments")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"The problem is still present after rain.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.previousStatus").value("OPEN"))
                .andExpect(jsonPath("$.newStatus").value("OPEN"))
                .andExpect(jsonPath("$.comment").value("The problem is still present after rain."))
                .andExpect(jsonPath("$.changedByName").value("Search Citizen"));

        mockMvc.perform(get("/api/v1/issues/" + issue.getId() + "/history")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].newStatus").value("OPEN"));
        assert issues.findById(issue.getId()).orElseThrow().getStatus() == IssueStatus.OPEN;
    }

    @Test
    void citizenCannotAddFollowUpCommentToAnotherCitizensIssue() throws Exception {
        UserAccount owner = createCitizen("follow-up-owner-private");
        UserAccount other = createCitizen("follow-up-other-private");
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issues.saveAndFlush(new CivicIssue("Private follow-up", "Owner-only report.", category, owner));
        mockMvc.perform(post("/api/v1/issues/" + issue.getId() + "/comments")
                        .with(jwt().jwt(token -> token.subject(other.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"I can see this issue\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void followUpCommentMustNotBeBlank() throws Exception {
        UserAccount citizen = createCitizen("follow-up-empty");
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        CivicIssue issue = issues.saveAndFlush(new CivicIssue("Empty follow-up", "A report awaiting review.", category, citizen));
        mockMvc.perform(post("/api/v1/issues/" + issue.getId() + "/comments")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidPageSizes() throws Exception {
        UserAccount citizen = createCitizen("page-size");
        mockMvc.perform(get("/api/v1/issues/mine/search?size=1000")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isBadRequest());
    }


    @Test
    void filtersIssuesByPriorityAndCreationTime() throws Exception {
        UserAccount citizen = createCitizen("priority-filter");
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        issues.saveAndFlush(new CivicIssue("Medium priority report", "A report for priority filtering.", category, citizen));

        mockMvc.perform(get("/api/v1/issues/mine/search?priority=MEDIUM")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].priority").value("MEDIUM"));

        mockMvc.perform(get("/api/v1/issues/mine/search?createdFrom=2099-01-01T00:00:00Z")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void rejectsReversedCreationTimeRange() throws Exception {
        UserAccount citizen = createCitizen("date-range");
        mockMvc.perform(get("/api/v1/issues/mine/search?createdFrom=2030-01-02T00:00:00Z&createdTo=2030-01-01T00:00:00Z")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isBadRequest());
    }

    private UserAccount createCitizen(String prefix) {
        String email = prefix + "-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Search Citizen", email, encoder.encode("Strong-Password-123!"), UserRole.CITIZEN));
    }
}
