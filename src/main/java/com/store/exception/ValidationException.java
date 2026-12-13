package com.store.exception;

/**
 * Ошибка валидации входных данных.
 */
public class ValidationException extends AppException {
    public ValidationException(String message) {
        super(message);
    }
}
