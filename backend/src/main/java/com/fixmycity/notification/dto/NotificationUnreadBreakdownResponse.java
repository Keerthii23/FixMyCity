package com.fixmycity.notification.dto;

import com.fixmycity.notification.NotificationType;
import java.util.Map;

public record NotificationUnreadBreakdownResponse(Map<NotificationType, Long> unreadByType) {
    public NotificationUnreadBreakdownResponse {
        unreadByType = Map.copyOf(unreadByType);
    }
}
