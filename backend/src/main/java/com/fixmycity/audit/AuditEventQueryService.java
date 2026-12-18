package com.fixmycity.audit;

import com.fixmycity.audit.dto.AuditEventPageResponse;
import com.fixmycity.audit.dto.AuditEventResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.fixmycity.common.exception.ResourceNotFoundException;
import org.springframework.data.jpa.domain.Specification;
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
        return getRecentEvents(page, size, action, null, null, null, null);
    }

    public AuditEventPageResponse getRecentEvents(int page, int size, AuditAction action,
                                                   Long actorId, String resourceType,
                                                   Instant occurredFrom, Instant occurredTo) {
        if (page < 0) throw new IllegalArgumentException("Page index cannot be negative.");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100.");
        if (actorId != null && actorId < 1) throw new IllegalArgumentException("Actor ID must be positive.");
        if (occurredFrom != null && occurredTo != null && occurredFrom.isAfter(occurredTo)) {
            throw new IllegalArgumentException("The start timestamp must not be after the end timestamp.");
        }

        String normalizedResourceType = null;
        if (resourceType != null) {
            normalizedResourceType = resourceType.trim();
            if (normalizedResourceType.isEmpty() || normalizedResourceType.length() > 40) {
                throw new IllegalArgumentException("Resource type must contain between 1 and 40 characters.");
            }
            normalizedResourceType = normalizedResourceType.toUpperCase(Locale.ROOT);
        }

        final String resourceFilter = normalizedResourceType;
        Specification<AuditEvent> specification = (root, query, criteriaBuilder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            if (action != null) predicates.add(criteriaBuilder.equal(root.get("action"), action));
            if (actorId != null) predicates.add(criteriaBuilder.equal(root.get("actor").get("id"), actorId));
            if (resourceFilter != null) predicates.add(criteriaBuilder.equal(
                    criteriaBuilder.upper(root.get("resourceType")), resourceFilter));
            if (occurredFrom != null) predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                    root.get("occurredAt"), occurredFrom));
            if (occurredTo != null) predicates.add(criteriaBuilder.lessThanOrEqualTo(
                    root.get("occurredAt"), occurredTo));
            return criteriaBuilder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };

        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id")));
        Page<AuditEvent> events = repository.findAll(specification, pageable);
        return new AuditEventPageResponse(events.getContent().stream().map(this::toResponse).toList(),
                events.getNumber(), events.getSize(), events.getTotalElements(),
                events.getTotalPages(), events.isFirst(), events.isLast());
    }

    public AuditEventResponse getEvent(Long eventId) {
        AuditEvent event = repository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("The requested audit event was not found."));
        return toResponse(event);
    }

    private AuditEventResponse toResponse(AuditEvent event) {
        return new AuditEventResponse(event.getId(), event.getActor().getId(),
                event.getActor().getRole().name(), event.getAction(), event.getResourceType(),
                event.getResourceId(), event.getSummary(), event.getRequestId(), event.getOccurredAt());
    }
}
