package com.fixmycity.auth.dto;

import com.fixmycity.user.UserRole;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserSummary user
) {
    public record UserSummary(Long id, String fullName, String email, UserRole role) {
    }
}
