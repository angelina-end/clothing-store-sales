package com.store.dao;

import com.store.exception.DataAccessException;
import com.store.util.DatabaseManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Function;

/**
 * Ручное управление JDBC-транзакциями:
 * setAutoCommit(false) → commit() / rollback() с восстановлением autoCommit(true) в finally.
 */
public class JdbcTransactionManager implements TransactionManager {

    @Override
    public <T> T inTransaction(Function<Connection, T> action) {
        try (Connection conn = DatabaseManager.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = action.apply(conn);
                conn.commit();
                return result;
            } catch (RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw e;
            } catch (Exception e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw new DataAccessException("Ошибка внутри транзакции", e);
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // соединение всё равно закроется try-with-resources
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка транзакции", e);
        }
    }
}
