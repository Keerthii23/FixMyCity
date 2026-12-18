package com.fixmycity.notification;

import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.issue.CivicIssue;
import com.fixmycity.issue.IssueStatus;
import com.fixmycity.notification.dto.NotificationReadAllResponse;
import com.fixmycity.notification.dto.NotificationUnreadBreakdownResponse;
import com.fixmycity.notification.dto.NotificationResponse;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.EnumMap;
import java.util.Map;

@Service
@Transactional
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final UserAccountRepository userAccountRepository;

    public NotificationService(NotificationRepository notificationRepository, UserAccountRepository userAccountRepository) {
        this.notificationRepository = notificationRepository;
        this.userAccountRepository = userAccountRepository;
    }

    public void createIssueStatusChanged(CivicIssue issue, IssueStatus previous, IssueStatus next) {
        String message = "Your report #" + issue.getId() + " moved from " + previous + " to " + next + ".";
        notificationRepository.save(new Notification(issue.getReporter(), issue, NotificationType.ISSUE_STATUS_CHANGED,
                "Issue status updated", message));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(String email) {
        UserAccount recipient = findEnabledRecipient(email);
        return notificationRepository.findAllByRecipientIdOrderByCreatedAtDesc(recipient.getId())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(String email) {
        UserAccount recipient = findEnabledRecipient(email);
        return notificationRepository.countByRecipientIdAndReadAtIsNull(recipient.getId());
    }

    @Transactional(readOnly = true)
    public NotificationUnreadBreakdownResponse getUnreadBreakdown(String email) {
        UserAccount recipient = findEnabledRecipient(email);
        Map<NotificationType, Long> counts = new EnumMap<>(NotificationType.class);
        for (NotificationType type : NotificationType.values()) counts.put(type, 0L);
        for (Object[] row : notificationRepository.countUnreadByTypeForRecipient(recipient.getId())) {
            counts.put((NotificationType) row[0], (Long) row[1]);
        }
        return new NotificationUnreadBreakdownResponse(counts);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMyNotifications(String email, int page, int size, boolean unreadOnly, NotificationType type) {
        UserAccount recipient = findEnabledRecipient(email);
        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Notification> notifications;
        if (type != null && unreadOnly) {
            notifications = notificationRepository.findAllByRecipientIdAndTypeAndReadAtIsNull(recipient.getId(), type, pageable);
        } else if (type != null) {
            notifications = notificationRepository.findAllByRecipientIdAndType(recipient.getId(), type, pageable);
        } else if (unreadOnly) {
            notifications = notificationRepository.findAllByRecipientIdAndReadAtIsNull(recipient.getId(), pageable);
        } else {
            notifications = notificationRepository.findAllByRecipientId(recipient.getId(), pageable);
        }
        return notifications.map(this::toResponse);
    }

    public NotificationResponse markRead(String email, Long id) {
        UserAccount recipient = findEnabledRecipient(email);
        Notification notification = notificationRepository.findByIdAndRecipientId(id, recipient.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested notification was not found."));
        notification.markRead();
        return toResponse(notificationRepository.save(notification));
    }

    public NotificationReadAllResponse markAllRead(String email) {
        UserAccount recipient = findEnabledRecipient(email);
        int updatedCount = notificationRepository.markAllUnreadAsRead(recipient.getId(), java.time.Instant.now());
        return new NotificationReadAllResponse(updatedCount);
    }

    private UserAccount findEnabledRecipient(String email) {
        return userAccountRepository.findByEmailIgnoreCase(email).filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(),
                n.getIssue() == null ? null : n.getIssue().getId(), n.getCreatedAt(), n.getReadAt(),
                n.getReadAt() != null);
    }
}
