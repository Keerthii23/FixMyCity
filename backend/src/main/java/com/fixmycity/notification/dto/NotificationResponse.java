package com.fixmycity.notification.dto;

import com.fixmycity.notification.NotificationType;
import java.time.Instant;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        Long issueId,
        Instant createdAt,
        Instant readAt,
        boolean read
) {
}
