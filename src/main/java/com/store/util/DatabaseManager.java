package com.store.util;

import com.store.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Выдаёт новое соединение на каждую операцию. Настройки берутся из config.properties
 * в рабочей папке; без файла используется локальная файловая H2.
 */
public final class DatabaseManager {

    private static final Properties PROPS = loadConfig();

    private DatabaseManager() {
    }

    private static Properties loadConfig() {
        Properties props = new Properties();
        Path file = Path.of("config.properties");
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            } catch (IOException e) {
                throw new DataAccessException("Не удалось прочитать config.properties", e);
            }
        }
        return props;
    }

    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(
                    PROPS.getProperty("db.url", "jdbc:h2:file:./data/storedb;AUTO_SERVER=TRUE"),
                    PROPS.getProperty("db.user", "sa"),
                    PROPS.getProperty("db.password", ""));
        } catch (SQLException e) {
            throw new DataAccessException("Нет соединения с базой данных", e);
        }
    }
}
