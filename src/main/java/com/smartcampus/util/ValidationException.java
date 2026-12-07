package com.smartcampus.util;

/**
 * A recoverable, user-facing validation or business-rule error.
 */
public class ValidationException extends Exception {

    /** Creates a validation error with a user-facing message. */
    public ValidationException(String message) {
        super(message);
    }

    /** Creates a validation error that also retains the underlying cause. */
    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
