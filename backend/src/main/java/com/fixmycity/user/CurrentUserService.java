package com.fixmycity.user;

import com.fixmycity.audit.AuditEventService;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.user.dto.CurrentUserResponse;
import com.fixmycity.user.dto.ChangePasswordRequest;
import com.fixmycity.auth.InvalidCredentialsException;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.fixmycity.user.dto.UpdateProfileRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CurrentUserService {
    private final UserAccountRepository userAccountRepository;
    private final AuditEventService auditEventService;
    private final PasswordEncoder passwordEncoder;

    public CurrentUserService(UserAccountRepository userAccountRepository, AuditEventService auditEventService, PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.auditEventService = auditEventService;
        this.passwordEncoder = passwordEncoder;
    }

    public CurrentUserResponse getCurrentUser(String authenticatedEmail) {
        return toResponse(findEnabledAccount(authenticatedEmail));
    }

    @Transactional
    public CurrentUserResponse updateProfile(String authenticatedEmail, UpdateProfileRequest request) {
        UserAccount account = findEnabledAccount(authenticatedEmail);
        account.updateFullName(request.fullName().trim());
        UserAccount saved = userAccountRepository.saveAndFlush(account);
        auditEventService.recordProfileUpdated(saved);
        return toResponse(saved);
    }

    @Transactional
    public void changePassword(String authenticatedEmail, ChangePasswordRequest request) {
        UserAccount account = findEnabledAccount(authenticatedEmail);
        if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must not exceed 72 UTF-8 bytes.");
        }
        if (passwordEncoder.matches(request.newPassword(), account.getPasswordHash())) {
            throw new IllegalArgumentException("New password must be different from the current password.");
        }
        account.updatePasswordHash(passwordEncoder.encode(request.newPassword()));
        UserAccount saved = userAccountRepository.saveAndFlush(account);
        auditEventService.recordPasswordChanged(saved);
    }

    private UserAccount findEnabledAccount(String email) {
        return userAccountRepository.findByEmailIgnoreCase(email)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
    }

    private CurrentUserResponse toResponse(UserAccount account) {
        return new CurrentUserResponse(account.getId(), account.getFullName(), account.getEmail(),
                account.getRole(), account.getCreatedAt(), account.getUpdatedAt());
    }
}
