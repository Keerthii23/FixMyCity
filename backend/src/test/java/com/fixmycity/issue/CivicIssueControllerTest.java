package com.fixmycity.issue;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CivicIssueControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void citizenCanSubmitIssueAndServerSetsInitialWorkflowValues() throws Exception {
        String email = "issue-" + java.util.UUID.randomUUID() + "@example.test";
        UserAccount citizen = userRepository.saveAndFlush(new UserAccount(
                "Issue Reporter", email, passwordEncoder.encode("Strong-Password-123!"), UserRole.CITIZEN
        ));

        mockMvc.perform(post("/api/v1/issues")
                        .with(jwt().jwt(token -> token.subject(email)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Broken street light","description":"The light near the public park is not working.","categoryId":2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Broken street light"))
                .andExpect(jsonPath("$.categoryName").value("Street Lighting"))
                .andExpect(jsonPath("$.reporterId").value(citizen.getId()))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.slaDueAt").isNotEmpty())
                .andExpect(jsonPath("$.slaBreached").value(false));
    }

    @Test
    void issueSubmissionValidatesRequiredFields() throws Exception {
        String email = "invalid-issue-" + java.util.UUID.randomUUID() + "@example.test";
        userRepository.saveAndFlush(new UserAccount(
                "Issue Reporter", email, passwordEncoder.encode("Strong-Password-123!"), UserRole.CITIZEN
        ));

        mockMvc.perform(post("/api/v1/issues")
                        .with(jwt().jwt(token -> token.subject(email)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" ","description":"","categoryId":2}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title").exists())
                .andExpect(jsonPath("$.validationErrors.description").exists());
    }

    @Test
    void issueSubmissionRejectsUnknownCategory() throws Exception {
        String email = "unknown-category-" + java.util.UUID.randomUUID() + "@example.test";
        userRepository.saveAndFlush(new UserAccount(
                "Issue Reporter", email, passwordEncoder.encode("Strong-Password-123!"), UserRole.CITIZEN
        ));

        mockMvc.perform(post("/api/v1/issues")
                        .with(jwt().jwt(token -> token.subject(email)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Broken street light","description":"The light is not working.","categoryId":99999}
                                """))
                .andExpect(status().isNotFound());
    }
}
