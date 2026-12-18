package com.fixmycity.issue;
public class InvalidStatusTransitionException extends RuntimeException {
 public InvalidStatusTransitionException(IssueStatus current,IssueStatus requested){super("Issue status cannot transition from "+current+" to "+requested+".");}
}
