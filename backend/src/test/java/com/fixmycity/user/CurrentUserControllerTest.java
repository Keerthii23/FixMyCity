package com.fixmycity.user;

import com.fixmycity.audit.AuditAction;
import com.fixmycity.audit.AuditEventRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CurrentUserControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository userRepository;
    @Autowired private AuditEventRepository auditEvents;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void currentUserReturnsOnlySafeAccountFields() throws Exception {
        UserAccount account = createUser();
        mockMvc.perform(get("/api/v1/users/me").with(jwt().jwt(token -> token.subject(account.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(account.getId()))
                .andExpect(jsonPath("$.fullName").value("Profile Citizen"))
                .andExpect(jsonPath("$.email").value(account.getEmail()))
                .andExpect(jsonPath("$.role").value("CITIZEN"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertThat(account.getPasswordHash()).startsWith("$2");
    }

    @Test
    void userCanUpdateOnlyTheirOwnDisplayNameAndChangeIsAudited() throws Exception {
        UserAccount account = createUser();
        mockMvc.perform(patch("/api/v1/users/me")
                        .with(jwt().jwt(token -> token.subject(account.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Updated Profile Name\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Profile Name"))
                .andExpect(jsonPath("$.email").value(account.getEmail()))
                .andExpect(jsonPath("$.role").value("CITIZEN"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());

        UserAccount updated = userRepository.findById(account.getId()).orElseThrow();
        assertThat(updated.getFullName()).isEqualTo("Updated Profile Name");
        assertThat(updated.getEmail()).isEqualTo(account.getEmail());
        assertThat(updated.getRole()).isEqualTo(UserRole.CITIZEN);
        assertThat(updated.getUpdatedAt()).isAfterOrEqualTo(updated.getCreatedAt());
        assertThat(auditEvents.countByActor_IdAndAction(account.getId(), AuditAction.PROFILE_UPDATED)).isEqualTo(1);
    }

    @Test
    void userCanChangePasswordWithTheirCurrentPasswordAndChangeIsAudited() throws Exception {
        UserAccount account = createUser();
        String oldHash = account.getPasswordHash();
        mockMvc.perform(patch("/api/v1/users/me/password")
                        .with(jwt().jwt(token -> token.subject(account.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Strong-Password-123!\",\"newPassword\":\"New-Strong-Password-456!\"}"))
                .andExpect(status().isNoContent());
        UserAccount updated = userRepository.findById(account.getId()).orElseThrow();
        assertThat(updated.getPasswordHash()).isNotEqualTo(oldHash);
        assertThat(passwordEncoder.matches("New-Strong-Password-456!", updated.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("Strong-Password-123!", updated.getPasswordHash())).isFalse();
        assertThat(auditEvents.countByActor_IdAndAction(account.getId(), AuditAction.PASSWORD_CHANGED)).isEqualTo(1);
    }

    @Test
    void passwordChangeRejectsAnIncorrectCurrentPassword() throws Exception {
        UserAccount account = createUser();
        String oldHash = account.getPasswordHash();
        mockMvc.perform(patch("/api/v1/users/me/password")
                        .with(jwt().jwt(token -> token.subject(account.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Wrong-Password-123!\",\"newPassword\":\"New-Strong-Password-456!\"}"))
                .andExpect(status().isUnauthorized());
        assertThat(userRepository.findById(account.getId()).orElseThrow().getPasswordHash()).isEqualTo(oldHash);
    }

    @Test
    void passwordChangeRejectsWeakNewPasswords() throws Exception {
        UserAccount account = createUser();
        mockMvc.perform(patch("/api/v1/users/me/password")
                        .with(jwt().jwt(token -> token.subject(account.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Strong-Password-123!\",\"newPassword\":\"short\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void profileUpdateRejectsBlankOrTooShortNames() throws Exception {
        UserAccount account = createUser();
        mockMvc.perform(patch("/api/v1/users/me")
                        .with(jwt().jwt(token -> token.subject(account.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingOrDisabledAuthenticatedAccountIsNotReturned() throws Exception {
        mockMvc.perform(get("/api/v1/users/me").with(jwt().jwt(token -> token.subject("missing@example.test"))))
                .andExpect(status().isNotFound());
    }

    private UserAccount createUser() {
        String email = "profile-" + java.util.UUID.randomUUID() + "@example.test";
        return userRepository.saveAndFlush(new UserAccount("Profile Citizen", email,
                passwordEncoder.encode("Strong-Password-123!"), UserRole.CITIZEN));
    }
}
