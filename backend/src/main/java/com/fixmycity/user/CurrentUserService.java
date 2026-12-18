package com.fixmycity.user;

import com.fixmycity.audit.AuditEventService;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.user.dto.CurrentUserResponse;
import com.fixmycity.user.dto.UpdateProfileRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CurrentUserService {
    private final UserAccountRepository userAccountRepository;
    private final AuditEventService auditEventService;

    public CurrentUserService(UserAccountRepository userAccountRepository, AuditEventService auditEventService) {
        this.userAccountRepository = userAccountRepository;
        this.auditEventService = auditEventService;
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

    private UserAccount findEnabledAccount(String email) {
        return userAccountRepository.findByEmailIgnoreCase(email)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
    }

    private CurrentUserResponse toResponse(UserAccount account) {
        return new CurrentUserResponse(account.getId(), account.getFullName(), account.getEmail(),
                account.getRole(), account.getCreatedAt());
    }
}
