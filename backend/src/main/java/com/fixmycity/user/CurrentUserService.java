package com.fixmycity.user;

import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.user.dto.CurrentUserResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CurrentUserService {

    private final UserAccountRepository userAccountRepository;

    public CurrentUserService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    public CurrentUserResponse getCurrentUser(String authenticatedEmail) {
        UserAccount account = userAccountRepository.findByEmailIgnoreCase(authenticatedEmail)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));

        return new CurrentUserResponse(
                account.getId(),
                account.getFullName(),
                account.getEmail(),
                account.getRole(),
                account.getCreatedAt()
        );
    }
}
