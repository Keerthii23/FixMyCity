package com.fixmycity.notification;

import com.fixmycity.notification.dto.NotificationReadAllResponse;
import com.fixmycity.notification.dto.NotificationResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/mine")
    public List<NotificationResponse> getMyNotifications(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.getMyNotifications(jwt.getSubject());
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationResponse markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable Long notificationId) {
        return notificationService.markRead(jwt.getSubject(), notificationId);
    }

    @PostMapping("/read-all")
    public NotificationReadAllResponse markAllRead(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.markAllRead(jwt.getSubject());
    }
}
