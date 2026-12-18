package com.fixmycity.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fixmycity.audit.AuditEventService;
import com.fixmycity.auth.dto.AuthResponse;
import com.fixmycity.auth.dto.LoginRequest;
import com.fixmycity.auth.dto.RegisterRequest;
import com.fixmycity.common.exception.DuplicateResourceException;
import com.fixmycity.security.JwtTokenService;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;

@Service
public class AuthService {

    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final AuditEventService auditEventService;
    private final long accessTokenTtlSeconds;

    public AuthService(
            UserAccountRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            AuditEventService auditEventService,
            @Value("${security.jwt.access-token-ttl:PT15M}") Duration accessTokenTtl) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.auditEventService = auditEventService;
        this.accessTokenTtlSeconds = accessTokenTtl.toSeconds();
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }
        validateBcryptPasswordLength(request.password());

        UserAccount account = new UserAccount(
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password()),
                UserRole.CITIZEN
        );
        UserAccount saved = userRepository.saveAndFlush(account);
        auditEventService.recordAccountRegistered(saved);
        return createResponse(saved);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        UserAccount account = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!account.isEnabled() || !passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        auditEventService.recordLoginSucceeded(account);
        return createResponse(account);
    }

    private AuthResponse createResponse(UserAccount account) {
        String token = jwtTokenService.createAccessToken(
                account.getEmail(),
                List.of(account.getRole().name())
        );
        return new AuthResponse(
                token,
                "Bearer",
                accessTokenTtlSeconds,
                new AuthResponse.UserSummary(
                        account.getId(),
                        account.getFullName(),
                        account.getEmail(),
                        account.getRole()
                )
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validateBcryptPasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must not exceed 72 UTF-8 bytes.");
        }
    }
}
