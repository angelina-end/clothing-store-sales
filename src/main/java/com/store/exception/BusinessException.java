package com.store.exception;

/**
 * Нарушение бизнес-правил (недостаточно товара, недопустимый статус и т.д.).
 */
public class BusinessException extends AppException {
    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
