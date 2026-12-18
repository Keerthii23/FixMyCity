package com.fixmycity.feedback;

public class FeedbackNotAllowedException extends RuntimeException {
    public FeedbackNotAllowedException(String message) { super(message); }
}
