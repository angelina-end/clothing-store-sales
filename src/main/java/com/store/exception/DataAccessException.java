package com.store.exception;

/**
 * Ошибка доступа к данным (JDBC).
 */
public class DataAccessException extends AppException {
    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
