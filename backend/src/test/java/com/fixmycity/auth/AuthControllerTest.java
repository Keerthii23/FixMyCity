package com.fixmycity.auth;

import java.util.UUID;

import com.fixmycity.audit.AuditAction;
import com.fixmycity.audit.AuditEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userRepository;

    @Autowired
    private AuditEventRepository auditEventRepository;

    @Test
    void registrationCreatesCitizenAndReturnsBearerToken() throws Exception {
        String email = uniqueEmail();
        String request = """
                {
                  "fullName": "Test Citizen",
                  "email": "%s",
                  "password": "Strong-Test-Password-123!",
                  "role": "SYSTEM_ADMIN"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value("CITIZEN"));

        var saved = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(saved.getRole()).isEqualTo(UserRole.CITIZEN);
        assertThat(saved.getPasswordHash()).isNotEqualTo("Strong-Test-Password-123!");
        assertThat(auditEventRepository.countByActor_IdAndAction(
                saved.getId(), AuditAction.ACCOUNT_REGISTERED)).isEqualTo(1);
    }

    @Test
    void registrationNormalizesEmailAndRejectsDuplicates() throws Exception {
        String email = uniqueEmail();
        String payload = """
                {"fullName":"Test Citizen","email":"%s","password":"Strong-Test-Password-123!"}
                """.formatted(email.toUpperCase());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated());

        String duplicate = """
                {"fullName":"Another Citizen","email":"%s","password":"Strong-Test-Password-123!"}
                """.formatted(email);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(duplicate))
                .andExpect(status().isConflict());
    }

    @Test
    void loginIsCaseInsensitiveAndReturnsBearerToken() throws Exception {
        String email = uniqueEmail();
        register(email);

        String payload = """
                {"email":"%s","password":"Strong-Test-Password-123!"}
                """.formatted(email.toUpperCase());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("CITIZEN"));

        var saved = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(auditEventRepository.countByActor_IdAndAction(
                saved.getId(), AuditAction.LOGIN_SUCCEEDED)).isEqualTo(1);
    }

    @Test
    void loginUsesSameUnauthorizedResponseForUnknownEmailAndWrongPassword() throws Exception {
        String payload = """
                {"email":"unknown-%s@example.test","password":"Wrong-Password-123!"}
                """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email or password is incorrect."));
    }

    @Test
    void protectedRoutesRequireValidBearerAuthentication() throws Exception {
        mockMvc.perform(get("/api/private-resource"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/private-resource")
                        .with(jwt().jwt(jwt -> jwt.claim("roles", java.util.List.of("CITIZEN")))))
                .andExpect(status().isNotFound());
    }

    @Test
    void registrationRejectsPasswordsShorterThanPolicy() throws Exception {
        String payload = """
                {"fullName":"Test Citizen","email":"short-password-%s@example.test","password":"short"}
                """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }

    private void register(String email) throws Exception {
        String payload = """
                {"fullName":"Test Citizen","email":"%s","password":"Strong-Test-Password-123!"}
                """.formatted(email);
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated());
    }

    private String uniqueEmail() {
        return "citizen-" + UUID.randomUUID() + "@example.test";
    }
}
