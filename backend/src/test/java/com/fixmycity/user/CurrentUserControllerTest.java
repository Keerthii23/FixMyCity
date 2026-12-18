package com.fixmycity.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CurrentUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void currentUserReturnsOnlySafeAccountFields() throws Exception {
        String email = "profile-" + java.util.UUID.randomUUID() + "@example.test";
        UserAccount account = userRepository.saveAndFlush(new UserAccount(
                "Profile Citizen", email, passwordEncoder.encode("Strong-Password-123!"), UserRole.CITIZEN
        ));

        mockMvc.perform(get("/api/v1/users/me")
                        .with(jwt().jwt(token -> token.subject(email))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(account.getId()))
                .andExpect(jsonPath("$.fullName").value("Profile Citizen"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("CITIZEN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        assertThat(account.getPasswordHash()).startsWith("$2");
    }

    @Test
    void missingOrDisabledAuthenticatedAccountIsNotReturned() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")
                        .with(jwt().jwt(token -> token.subject("missing@example.test"))))
                .andExpect(status().isNotFound());
    }
}
