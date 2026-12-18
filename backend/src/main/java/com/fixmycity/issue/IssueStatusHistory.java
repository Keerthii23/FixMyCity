package com.fixmycity.issue;
import com.fixmycity.user.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="issue_status_history")
public class IssueStatusHistory {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="issue_id",nullable=false) private CivicIssue issue;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="changed_by",nullable=false) private UserAccount changedBy;
 @Enumerated(EnumType.STRING) @Column(name="previous_status",nullable=false,length=24) private IssueStatus previousStatus;
 @Enumerated(EnumType.STRING) @Column(name="new_status",nullable=false,length=24) private IssueStatus newStatus;
 @Column(length=500) private String comment;
 @Column(name="changed_at",nullable=false,updatable=false) private Instant changedAt;
 protected IssueStatusHistory(){}
 public IssueStatusHistory(CivicIssue issue,UserAccount actor,IssueStatus previous,IssueStatus next,String comment){
  this.issue=issue;this.changedBy=actor;this.previousStatus=previous;this.newStatus=next;this.comment=comment==null||comment.isBlank()?null:comment.trim();
 }
 @PrePersist void onCreate(){changedAt=Instant.now();}
 public Long getId(){return id;} public CivicIssue getIssue(){return issue;} public UserAccount getChangedBy(){return changedBy;}
 public IssueStatus getPreviousStatus(){return previousStatus;} public IssueStatus getNewStatus(){return newStatus;}
 public String getComment(){return comment;} public Instant getChangedAt(){return changedAt;}
}
