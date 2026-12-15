package com.store.dao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/** Интеграционные тесты реальных JDBC-транзакций на файловой H2. */
class JdbcTransactionManagerTest {

    @TempDir
    Path tempDir;

    private String jdbcUrl() {
        return "jdbc:h2:file:" + tempDir.resolve("transaction-test").toAbsolutePath();
    }

    private Connection newConnection() throws Exception {
        return DriverManager.getConnection(jdbcUrl(), "sa", "");
    }

    private void createTable() throws Exception {
        try (Connection connection = newConnection(); Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS tx_test (id INT PRIMARY KEY)");
        }
    }

    @Test
    void transactionCommitsSuccessfully() throws Exception {
        createTable();
        JdbcTransactionManager manager = new JdbcTransactionManager(() -> {
            try {
                return newConnection();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });

        manager.inTransaction(connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("INSERT INTO tx_test(id) VALUES (1)");
                return null;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });

        try (Connection connection = newConnection(); Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM tx_test")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }
    }

    @Test
    void transactionRollsBackOnRuntimeException() throws Exception {
        createTable();
        JdbcTransactionManager manager = new JdbcTransactionManager(() -> {
            try {
                return newConnection();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });

        assertThrows(IllegalArgumentException.class, () -> manager.inTransaction(connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("INSERT INTO tx_test(id) VALUES (2)");
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            throw new IllegalArgumentException("force rollback");
        }));

        try (Connection connection = newConnection(); Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM tx_test")) {
            assertTrue(rs.next());
            assertEquals(0, rs.getInt(1));
        }
    }

    @Test
    void autoCommitIsRestoredToTrueBeforeConnectionClose() {
        AtomicBoolean autoCommitTrueWasSet = new AtomicBoolean(false);
        JdbcTransactionManager manager = new JdbcTransactionManager(() -> {
            try {
                Connection delegate = newConnection();
                return (Connection) Proxy.newProxyInstance(
                        Connection.class.getClassLoader(),
                        new Class<?>[]{Connection.class},
                        (proxy, method, args) -> {
                            if ("setAutoCommit".equals(method.getName())
                                    && Boolean.TRUE.equals(args[0])) {
                                autoCommitTrueWasSet.set(true);
                            }
                            try {
                                return method.invoke(delegate, args);
                            } catch (InvocationTargetException e) {
                                throw e.getCause();
                            }
                        });
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });

        manager.inTransaction(connection -> null);
        assertTrue(autoCommitTrueWasSet.get(), "Transaction manager must restore autoCommit(true)");
    }
}
