package com.store.dao;

import com.store.exception.DataAccessException;
import com.store.util.DatabaseManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Ручное управление JDBC-транзакциями:
 * setAutoCommit(false) -> commit()/rollback() -> setAutoCommit(true).
 * Для каждой транзакции используется отдельное соединение.
 */
public class JdbcTransactionManager implements TransactionManager {

    private final Supplier<Connection> connectionProvider;

    /** Основной конструктор приложения. */
    public JdbcTransactionManager() {
        this(DatabaseManager::getConnection);
    }

    /** Конструктор с поставщиком соединений; удобен для изолированных JDBC-тестов. */
    public JdbcTransactionManager(Supplier<Connection> connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
    }

    @Override
    public <T> T inTransaction(Function<Connection, T> action) {
        Objects.requireNonNull(action, "action");

        try (Connection conn = connectionProvider.get()) {
            Throwable primaryFailure = null;
            try {
                conn.setAutoCommit(false);
                T result = action.apply(conn);
                conn.commit();
                return result;
            } catch (RuntimeException | Error e) {
                primaryFailure = e;
                rollback(conn, e);
                throw e;
            } catch (SQLException e) {
                DataAccessException wrapped = new DataAccessException("Ошибка выполнения JDBC-транзакции", e);
                primaryFailure = wrapped;
                rollback(conn, wrapped);
                throw wrapped;
            } finally {
                try {
                    if (!conn.isClosed()) {
                        // Требование проекта: после транзакции восстановить autoCommit(true).
                        conn.setAutoCommit(true);
                    }
                } catch (SQLException restoreException) {
                    if (primaryFailure != null) {
                        primaryFailure.addSuppressed(restoreException);
                    } else {
                        throw new DataAccessException("Не удалось восстановить autoCommit(true)", restoreException);
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка получения или закрытия JDBC-соединения", e);
        }
    }

    private void rollback(Connection conn, Throwable primaryFailure) {
        try {
            conn.rollback();
        } catch (SQLException rollbackException) {
            primaryFailure.addSuppressed(rollbackException);
        }
    }
}
