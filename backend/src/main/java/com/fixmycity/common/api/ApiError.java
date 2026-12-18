package com.fixmycity.common.api;

import java.time.Instant;
import java.util.Map;

/**
 * Stable error payload returned by the REST API.
 *
 * @param timestamp time at which the error was handled
 * @param status HTTP status code
 * @param error short HTTP status description
 * @param message safe, client-facing explanation
 * @param path request path that produced the error
 * @param validationErrors field or parameter validation messages, when applicable
 * @param requestId correlation identifier for tracing this request
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> validationErrors,
        String requestId
) {
    public ApiError {
        validationErrors = validationErrors == null ? Map.of() : Map.copyOf(validationErrors);
    }
}
