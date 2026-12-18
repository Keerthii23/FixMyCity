package com.fixmycity.audit;

import com.fixmycity.audit.dto.AuditEventPageResponse;
import com.fixmycity.audit.dto.AuditEventResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuditEventQueryService {
    private final AuditEventRepository repository;

    public AuditEventQueryService(AuditEventRepository repository) {
        this.repository = repository;
    }

    public AuditEventPageResponse getRecentEvents(int page, int size, AuditAction action) {
        if (page < 0) throw new IllegalArgumentException("Page index cannot be negative.");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100.");

        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id")));
        Page<AuditEvent> events = action == null
                ? repository.findAll(pageable)
                : repository.findAllByAction(action, pageable);
        return new AuditEventPageResponse(events.getContent().stream().map(event ->
                new AuditEventResponse(event.getId(), event.getActor().getId(),
                        event.getActor().getRole().name(), event.getAction(), event.getResourceType(),
                        event.getResourceId(), event.getSummary(), event.getRequestId(), event.getOccurredAt())
        ).toList(), events.getNumber(), events.getSize(), events.getTotalElements(),
                events.getTotalPages(), events.isFirst(), events.isLast());
    }
}
