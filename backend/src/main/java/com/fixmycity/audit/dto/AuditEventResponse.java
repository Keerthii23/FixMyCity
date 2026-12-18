package com.fixmycity.audit.dto;

import com.fixmycity.audit.AuditAction;
import java.time.Instant;

public record AuditEventResponse(Long id, Long actorId, String actorRole, AuditAction action,
                                 String resourceType, Long resourceId, String summary,
                                 String requestId, Instant occurredAt) {
}
