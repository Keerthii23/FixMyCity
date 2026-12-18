package com.fixmycity.audit;

import com.fixmycity.audit.dto.AuditEventPageResponse;
import com.fixmycity.audit.dto.AuditEventResponse;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/audit-events")
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
public class AuditEventController {
    private final AuditEventQueryService queryService;

    public AuditEventController(AuditEventQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/{eventId}")
    public AuditEventResponse getEvent(@PathVariable Long eventId) {
        return queryService.getEvent(eventId);
    }

    @GetMapping
    public AuditEventPageResponse getRecentEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) Long actorId,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant occurredTo) {
        return queryService.getRecentEvents(page, size, action, actorId, resourceType, occurredFrom, occurredTo);
    }
}
