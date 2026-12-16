package com.store.exception;

/**
 * прост родительский класс базовых ошибок выводящий сообщение ощибки + причину
 */
public class AppException extends RuntimeException {
    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
