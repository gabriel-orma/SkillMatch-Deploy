package com.example.skillmatchproject.exceptions;

public class AssessmentAlreadyCompletedException extends RuntimeException {
    public AssessmentAlreadyCompletedException(String message) {
        super(message);
    }
}
