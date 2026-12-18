package com.fixmycity.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findAllByRecipientIdOrderByCreatedAtDesc(Long recipientId);

    Page<Notification> findAllByRecipientId(Long recipientId, Pageable pageable);

    Page<Notification> findAllByRecipientIdAndReadAtIsNull(Long recipientId, Pageable pageable);

    Page<Notification> findAllByRecipientIdAndType(Long recipientId, NotificationType type, Pageable pageable);

    Page<Notification> findAllByRecipientIdAndTypeAndReadAtIsNull(Long recipientId, NotificationType type, Pageable pageable);

    List<Notification> findAllByRecipientIdAndReadAtIsNull(Long recipientId);

    long countByRecipientIdAndReadAtIsNull(Long recipientId);

    Optional<Notification> findByIdAndRecipientId(Long id, Long recipientId);
}
