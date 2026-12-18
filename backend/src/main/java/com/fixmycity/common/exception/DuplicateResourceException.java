package com.fixmycity.common.exception;

/**
 * Signals that an operation would create a duplicate domain resource.
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
