package com.fixmycity.issue;
import com.fixmycity.category.IssueCategory;
import com.fixmycity.department.Department;
import com.fixmycity.user.UserAccount;
import jakarta.persistence.*;
import org.hibernate.annotations.Formula;
import java.time.Instant;
@Entity @Table(name="civic_issues")
public class CivicIssue {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=120) private String title;
 @Column(nullable=false,length=5000) private String description;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="category_id",nullable=false) private IssueCategory category;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="reporter_id",nullable=false) private UserAccount reporter;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) private IssueStatus status;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private IssuePriority priority;
 @Formula("case priority when 'URGENT' then 4 when 'HIGH' then 3 when 'MEDIUM' then 2 else 1 end")
 private int priorityRank;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="assigned_employee_id") private UserAccount assignedEmployee;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="assigned_department_id") private Department assignedDepartment;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 protected CivicIssue() {}
 public CivicIssue(String title,String description,IssueCategory category,UserAccount reporter) {
  this.title=title; this.description=description; this.category=category; this.reporter=reporter;
  this.status=IssueStatus.OPEN; this.priority=IssuePriority.MEDIUM;
 }
 @PrePersist void onCreate(){Instant now=Instant.now();createdAt=now;updatedAt=now;}
 @PreUpdate void onUpdate(){updatedAt=Instant.now();}
 public void changeStatus(IssueStatus status){this.status=status;}
 public void assignTo(UserAccount employee){this.assignedEmployee=employee;this.assignedDepartment=employee.getDepartment();this.status=IssueStatus.ASSIGNED;}
 public Long getId(){return id;} public String getTitle(){return title;} public String getDescription(){return description;}
 public IssueCategory getCategory(){return category;} public UserAccount getReporter(){return reporter;}
 public IssueStatus getStatus(){return status;} public IssuePriority getPriority(){return priority;} public int getPriorityRank(){return priorityRank;}
 public UserAccount getAssignedEmployee(){return assignedEmployee;} public Department getAssignedDepartment(){return assignedDepartment;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
