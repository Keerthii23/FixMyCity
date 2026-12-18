package com.fixmycity.notification;

import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.issue.CivicIssue;
import com.fixmycity.issue.IssueStatus;
import com.fixmycity.notification.dto.NotificationReadAllResponse;
import com.fixmycity.notification.dto.NotificationResponse;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
        notificationRepository.save(new Notification(
                issue.getReporter(), issue, NotificationType.ISSUE_STATUS_CHANGED, "Issue status updated", message
        ));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(String email) {
        UserAccount recipient = findEnabledRecipient(email);
        return notificationRepository.findAllByRecipientIdOrderByCreatedAtDesc(recipient.getId())
                .stream().map(this::toResponse).toList();
    }

    public NotificationResponse markRead(String email, Long notificationId) {
        UserAccount recipient = findEnabledRecipient(email);
        Notification notification = notificationRepository.findByIdAndRecipientId(notificationId, recipient.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested notification was not found."));
        notification.markRead();
        return toResponse(notificationRepository.save(notification));
    }

    public NotificationReadAllResponse markAllRead(String email) {
        UserAccount recipient = findEnabledRecipient(email);
        List<Notification> unread = notificationRepository.findAllByRecipientIdAndReadAtIsNull(recipient.getId());
        unread.forEach(Notification::markRead);
        notificationRepository.saveAll(unread);
        return new NotificationReadAllResponse(unread.size());
    }

    private UserAccount findEnabledRecipient(String email) {
        return userAccountRepository.findByEmailIgnoreCase(email).filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(), notification.getType(), notification.getTitle(), notification.getMessage(),
                notification.getIssue() == null ? null : notification.getIssue().getId(),
                notification.getCreatedAt(), notification.getReadAt(), notification.getReadAt() != null
        );
    }
}
