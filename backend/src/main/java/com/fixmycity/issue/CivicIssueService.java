package com.fixmycity.issue;
import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.issue.dto.CreateIssueRequest;
import com.fixmycity.issue.dto.IssueResponse;
import com.fixmycity.issue.dto.UpdateIssueStatusRequest;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service @Transactional
public class CivicIssueService {
 private final CivicIssueRepository civicIssueRepository;
 private final IssueCategoryRepository issueCategoryRepository;
 private final UserAccountRepository userAccountRepository;
 private final IssueStatusHistoryRepository historyRepository;
 public CivicIssueService(CivicIssueRepository issueRepo,IssueCategoryRepository categoryRepo,
                          UserAccountRepository userRepo,IssueStatusHistoryRepository historyRepo){
  this.civicIssueRepository=issueRepo;this.issueCategoryRepository=categoryRepo;
  this.userAccountRepository=userRepo;this.historyRepository=historyRepo;
 }
 public IssueResponse createIssue(String email,CreateIssueRequest request){
  UserAccount reporter=findEnabledUser(email);
  IssueCategory category=issueCategoryRepository.findById(request.categoryId()).filter(IssueCategory::isActive)
   .orElseThrow(()->new ResourceNotFoundException("The selected issue category was not found."));
  return toResponse(civicIssueRepository.saveAndFlush(new CivicIssue(request.title().trim(),request.description().trim(),category,reporter)));
 }
 @Transactional(readOnly=true) public List<IssueResponse> getMyIssues(String email){
  UserAccount reporter=findEnabledUser(email);
  return civicIssueRepository.findAllByReporterIdOrderByCreatedAtDesc(reporter.getId()).stream().map(this::toResponse).toList();
 }
 @Transactional(readOnly=true) public IssueResponse getMyIssue(String email,Long id){
  UserAccount reporter=findEnabledUser(email);
  CivicIssue issue=civicIssueRepository.findByIdAndReporterId(id,reporter.getId())
   .orElseThrow(()->new ResourceNotFoundException("The requested issue was not found."));
  return toResponse(issue);
 }
 public IssueResponse transitionStatus(String email,Long issueId,UpdateIssueStatusRequest request){
  UserAccount actor=findEnabledUser(email);
  if(actor.getRole()==UserRole.CITIZEN) throw new AccessDeniedException("Only authorized staff can update issue status.");
  CivicIssue issue=civicIssueRepository.findById(issueId).orElseThrow(()->new ResourceNotFoundException("The requested issue was not found."));
  IssueStatus previous=issue.getStatus();
  if(!isAllowedTransition(previous,request.status())) throw new InvalidStatusTransitionException(previous,request.status());
  issue.changeStatus(request.status());
  CivicIssue saved=civicIssueRepository.saveAndFlush(issue);
  historyRepository.saveAndFlush(new IssueStatusHistory(saved,actor,previous,request.status(),request.comment()));
  return toResponse(saved);
 }
 private boolean isAllowedTransition(IssueStatus current,IssueStatus next){
  return switch(current){
   case OPEN -> next==IssueStatus.IN_REVIEW||next==IssueStatus.REJECTED;
   case IN_REVIEW -> next==IssueStatus.ASSIGNED||next==IssueStatus.REJECTED;
   case ASSIGNED -> next==IssueStatus.IN_PROGRESS||next==IssueStatus.REJECTED;
   case IN_PROGRESS -> next==IssueStatus.RESOLVED||next==IssueStatus.REJECTED;
   case RESOLVED,REJECTED -> false;
  };
 }
 private UserAccount findEnabledUser(String email){
  return userAccountRepository.findByEmailIgnoreCase(email).filter(UserAccount::isEnabled)
   .orElseThrow(()->new ResourceNotFoundException("The authenticated user account was not found."));
 }
 private IssueResponse toResponse(CivicIssue issue){
  return new IssueResponse(issue.getId(),issue.getTitle(),issue.getDescription(),issue.getCategory().getId(),
   issue.getCategory().getName(),issue.getReporter().getId(),issue.getStatus(),issue.getPriority(),issue.getCreatedAt(),issue.getUpdatedAt());
 }
}
