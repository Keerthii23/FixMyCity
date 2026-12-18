package com.fixmycity.notification;

import com.fixmycity.notification.dto.NotificationReadAllResponse;
import com.fixmycity.notification.dto.NotificationResponse;
import com.fixmycity.notification.dto.NotificationUnreadCountResponse;
import com.fixmycity.notification.dto.NotificationUnreadBreakdownResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/unread-count")
    public NotificationUnreadCountResponse getUnreadCount(@AuthenticationPrincipal Jwt jwt) {
        return new NotificationUnreadCountResponse(notificationService.getUnreadCount(jwt.getSubject()));
    }

    @GetMapping("/unread-count/by-type")
    public NotificationUnreadBreakdownResponse getUnreadBreakdown(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.getUnreadBreakdown(jwt.getSubject());
    }

    @GetMapping("/mine")
    public List<NotificationResponse> getMyNotifications(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.getMyNotifications(jwt.getSubject());
    }

    @GetMapping("/mine/page")
    public Page<NotificationResponse> getMyNotificationsPage(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(required = false) NotificationType type) {
        return notificationService.getMyNotifications(jwt.getSubject(), page, size, unreadOnly, type);
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationResponse markRead(@AuthenticationPrincipal Jwt jwt,
                                          @PathVariable Long notificationId) {
        return notificationService.markRead(jwt.getSubject(), notificationId);
    }

    @PostMapping("/read-all")
    public NotificationReadAllResponse markAllRead(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.markAllRead(jwt.getSubject());
    }
}
