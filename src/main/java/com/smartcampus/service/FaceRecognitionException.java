package com.smartcampus.service;

/**
 * A user-facing face recognition / camera failure.
 */
public class FaceRecognitionException extends Exception {

    public FaceRecognitionException(String message) {
        super(message);
    }

    public FaceRecognitionException(String message, Throwable cause) {
        super(message, cause);
    }
}
