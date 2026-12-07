package com.smartcampus.service;

/**
 * A user-facing face recognition / camera failure.
 */
public class FaceRecognitionException extends Exception {

    /** Creates a failure with a message safe to show in the UI. */
    public FaceRecognitionException(String message) {
        super(message);
    }

    /** Creates a failure that also retains the underlying cause for debugging. */
    public FaceRecognitionException(String message, Throwable cause) {
        super(message, cause);
    }
}
