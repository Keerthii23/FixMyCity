package com.fixmycity.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long>, JpaSpecificationExecutor<AuditEvent> {
    Page<AuditEvent> findAllByAction(AuditAction action, Pageable pageable);
    Page<AuditEvent> findAllByOrderByOccurredAtDesc(Pageable pageable);

    long countByActor_IdAndAction(Long actorId, AuditAction action);
}
