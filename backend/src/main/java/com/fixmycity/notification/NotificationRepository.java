package com.fixmycity.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findAllByRecipientIdOrderByCreatedAtDesc(Long recipientId);

    Page<Notification> findAllByRecipientId(Long recipientId, Pageable pageable);

    Page<Notification> findAllByRecipientIdAndReadAtIsNull(Long recipientId, Pageable pageable);

    Page<Notification> findAllByRecipientIdAndType(Long recipientId, NotificationType type, Pageable pageable);

    Page<Notification> findAllByRecipientIdAndTypeAndReadAtIsNull(Long recipientId, NotificationType type, Pageable pageable);

    List<Notification> findAllByRecipientIdAndReadAtIsNull(Long recipientId);

    long countByRecipientIdAndReadAtIsNull(Long recipientId);

    @Query("select notification.type, count(notification) from Notification notification where notification.recipient.id = :recipientId and notification.readAt is null group by notification.type")
    List<Object[]> countUnreadByTypeForRecipient(@Param("recipientId") Long recipientId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Notification notification set notification.readAt = :readAt " +
            "where notification.recipient.id = :recipientId and notification.readAt is null")
    int markAllUnreadAsRead(@Param("recipientId") Long recipientId, @Param("readAt") Instant readAt);

    Optional<Notification> findByIdAndRecipientId(Long id, Long recipientId);
}
