package com.fixmycity.common.exception;

import com.fixmycity.auth.InvalidCredentialsException;
import com.fixmycity.common.api.ApiError;
import com.fixmycity.department.DepartmentAssignmentException;
import com.fixmycity.feedback.FeedbackNotAllowedException;
import com.fixmycity.issue.InvalidStatusTransitionException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String GENERIC_ERROR_MESSAGE = "An unexpected error occurred. Please try again later.";

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentials(InvalidCredentialsException e, HttpServletRequest r) {
        return buildResponse(HttpStatus.UNAUTHORIZED, e.getMessage(), r, Map.of());
    }
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArgument(IllegalArgumentException e, HttpServletRequest r) {
        return buildResponse(HttpStatus.BAD_REQUEST, e.getMessage(), r, Map.of());
    }
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleResourceNotFound(ResourceNotFoundException e, HttpServletRequest r) {
        return buildResponse(HttpStatus.NOT_FOUND, e.getMessage(), r, Map.of());
    }
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResourceFound(NoResourceFoundException e, HttpServletRequest r) {
        return buildResponse(HttpStatus.NOT_FOUND, "The requested resource was not found.", r, Map.of());
    }
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException e, HttpServletRequest r) {
        return buildResponse(HttpStatus.FORBIDDEN, "You do not have permission to perform this action.", r, Map.of());
    }
    @ExceptionHandler(FeedbackNotAllowedException.class)
    public ResponseEntity<ApiError> handleFeedbackNotAllowed(FeedbackNotAllowedException e, HttpServletRequest r) {
        return buildResponse(HttpStatus.CONFLICT, e.getMessage(), r, Map.of());
    }
    @ExceptionHandler(DepartmentAssignmentException.class)
    public ResponseEntity<ApiError> handleDepartmentAssignment(DepartmentAssignmentException e, HttpServletRequest r) {
        return buildResponse(HttpStatus.CONFLICT, e.getMessage(), r, Map.of());
    }
    @ExceptionHandler(InvalidStatusTransitionException.class)
    public ResponseEntity<ApiError> handleInvalidStatusTransition(InvalidStatusTransitionException e, HttpServletRequest r) {
        return buildResponse(HttpStatus.CONFLICT, e.getMessage(), r, Map.of());
    }
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiError> handleDuplicateResource(DuplicateResourceException e, HttpServletRequest r) {
        return buildResponse(HttpStatus.CONFLICT, e.getMessage(), r, Map.of());
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpServletRequest r) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError f : e.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(f.getField(), f.getDefaultMessage() == null ? "Invalid value" : f.getDefaultMessage());
        }
        return buildResponse(HttpStatus.BAD_REQUEST, "One or more request fields are invalid.", r, errors);
    }
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException e, HttpServletRequest r) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v -> errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return buildResponse(HttpStatus.BAD_REQUEST, "One or more request parameters are invalid.", r, errors);
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> handleUnreadableRequest(Exception e, HttpServletRequest r) {
        return buildResponse(HttpStatus.BAD_REQUEST, "The request contains invalid or malformed values.", r, Map.of());
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrityViolation(DataIntegrityViolationException e, HttpServletRequest r) {
        log.warn("Request violated a database integrity constraint at {}", r.getRequestURI());
        return buildResponse(HttpStatus.CONFLICT, "The request conflicts with existing data.", r, Map.of());
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpectedException(Exception e, HttpServletRequest r) {
        log.error("Unhandled exception while processing {}", r.getRequestURI(), e);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, GENERIC_ERROR_MESSAGE, r, Map.of());
    }
    private ResponseEntity<ApiError> buildResponse(HttpStatus status, String message, HttpServletRequest request,
                                                   Map<String, String> errors) {
        return ResponseEntity.status(status).body(new ApiError(Instant.now(), status.value(), status.getReasonPhrase(),
                message, request.getRequestURI(), errors, MDC.get("requestId")));
    }
}
