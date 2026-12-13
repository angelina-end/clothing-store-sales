package com.store.dao;

import java.sql.Connection;
import java.util.function.Function;

/** Выполняет действие в одной транзакции: commit при успехе, rollback при ошибке. */
public interface TransactionManager {
    <T> T inTransaction(Function<Connection, T> action);
}
