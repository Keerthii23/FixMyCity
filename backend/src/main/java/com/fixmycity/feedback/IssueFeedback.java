package com.fixmycity.feedback;

import com.fixmycity.issue.CivicIssue;
import com.fixmycity.user.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "issue_feedback")
public class IssueFeedback {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issue_id", nullable = false, unique = true)
    private CivicIssue issue;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "citizen_id", nullable = false)
    private UserAccount citizen;
    @Column(nullable = false)
    private int rating;
    @Column(length = 1000)
    private String comment;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected IssueFeedback() { }
    public IssueFeedback(CivicIssue issue, UserAccount citizen, int rating, String comment) {
        this.issue = issue;
        this.citizen = citizen;
        this.rating = rating;
        this.comment = comment == null || comment.isBlank() ? null : comment.trim();
    }
    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
    public void update(int rating, String comment) {
        this.rating = rating;
        this.comment = comment == null || comment.isBlank() ? null : comment.trim();
    }
    public Long getId() { return id; }
    public CivicIssue getIssue() { return issue; }
    public UserAccount getCitizen() { return citizen; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
