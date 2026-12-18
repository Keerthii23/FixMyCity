package com.fixmycity.user.dto;

import java.time.Instant;

import com.fixmycity.user.UserRole;

public record CurrentUserResponse(
        Long id,
        String fullName,
        String email,
        UserRole role,
        Instant createdAt,
        Instant updatedAt
) {
}
