package com.store.exception;

/**
 * Сущность не найдена.
 */
public class EntityNotFoundException extends AppException {
    public EntityNotFoundException(String message) {
        super(message);
    }
}
