package com.example.skillmatchproject.exceptions;

public class NoVacanciesLeftException extends RuntimeException {
    public NoVacanciesLeftException(String message) {
        super(message);
    }
}
