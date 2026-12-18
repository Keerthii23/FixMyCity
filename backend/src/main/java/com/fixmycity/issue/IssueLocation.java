package com.fixmycity.issue;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "issue_locations")
public class IssueLocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issue_id", nullable = false, unique = true)
    private CivicIssue issue;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(length = 120)
    private String landmark;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected IssueLocation() {
    }

    public IssueLocation(CivicIssue issue, BigDecimal latitude, BigDecimal longitude, String address, String landmark) {
        this.issue = issue;
        this.latitude = latitude;
        this.longitude = longitude;
        this.address = address.trim();
        this.landmark = landmark == null || landmark.isBlank() ? null : landmark.trim();
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public CivicIssue getIssue() { return issue; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public String getAddress() { return address; }
    public String getLandmark() { return landmark; }
    public Instant getCreatedAt() { return createdAt; }
}
