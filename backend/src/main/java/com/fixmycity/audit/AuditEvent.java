package com.fixmycity.audit;

import com.fixmycity.user.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "audit_events", indexes = {
        @Index(name = "idx_audit_events_occurred", columnList = "occurred_at"),
        @Index(name = "idx_audit_events_resource", columnList = "resource_type, resource_id"),
        @Index(name = "idx_audit_events_actor", columnList = "actor_id, occurred_at")
})
public class AuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false)
    private UserAccount actor;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AuditAction action;
    @Column(name = "resource_type", nullable = false, length = 40)
    private String resourceType;
    @Column(name = "resource_id", nullable = false)
    private Long resourceId;
    @Column(nullable = false, length = 500)
    private String summary;
    @Column(name = "request_id", length = 64)
    private String requestId;
    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected AuditEvent() { }

    public AuditEvent(UserAccount actor, AuditAction action, String resourceType,
                      Long resourceId, String summary, String requestId) {
        this.actor = actor;
        this.action = action;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.summary = summary;
        this.requestId = requestId;
    }

    @PrePersist
    void onCreate() { occurredAt = Instant.now(); }

    public Long getId() { return id; }
    public UserAccount getActor() { return actor; }
    public AuditAction getAction() { return action; }
    public String getResourceType() { return resourceType; }
    public Long getResourceId() { return resourceId; }
    public String getSummary() { return summary; }
    public String getRequestId() { return requestId; }
    public Instant getOccurredAt() { return occurredAt; }
}
