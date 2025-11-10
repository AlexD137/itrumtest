package ru.jmdevelop.itrumtest.exception;

public class ServiceOverloadedException extends RuntimeException {
    public ServiceOverloadedException(String message) {
        super(message);
    }
}