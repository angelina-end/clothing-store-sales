package com.store.util;

import com.store.exception.DataAccessException;
import com.store.model.Category;
import com.store.model.Role;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Автоматическая инициализация схемы и начальных данных при «чистом старте».
 * Таблицы создаются из resources/schema.sql.
 */
public final class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    public static void initialize() {
        try (Connection conn = DatabaseManager.getConnection()) {
            createTables(conn);
            seedUsersIfEmpty(conn);
            seedBrandsIfEmpty(conn);
            seedProductsIfEmpty(conn);
        } catch (IOException | SQLException e) {
            throw new DataAccessException("Database initialization failed: " + e.getMessage(), e);
        }
    }

    private static void createTables(Connection conn) throws IOException, SQLException {
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream("/schema.sql");
             Statement st = conn.createStatement()) {
            if (in == null) {
                throw new DataAccessException("Не найден ресурс schema.sql");
            }
            String script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            for (String sql : script.split(";")) {
                if (!sql.isBlank()) {
                    st.execute(sql);
                }
            }
        }
    }

    private static void seedUsersIfEmpty(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            rs.next();
            if (rs.getInt(1) > 0) {
                return;
            }
        }
        String saltAdmin = PasswordUtil.generateSalt();
        String hashAdmin = PasswordUtil.hashPassword("admin123", saltAdmin);
        String saltCashier = PasswordUtil.generateSalt();
        String hashCashier = PasswordUtil.hashPassword("cashier123", saltCashier);

        String sql = "INSERT INTO users (username, password_hash, salt, role, full_name, active) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "admin");
            ps.setString(2, hashAdmin);
            ps.setString(3, saltAdmin);
            ps.setString(4, Role.ADMIN.name());
            ps.setString(5, "Администратор Системы");
            ps.setBoolean(6, true);
            ps.executeUpdate();

            ps.setString(1, "cashier");
            ps.setString(2, hashCashier);
            ps.setString(3, saltCashier);
            ps.setString(4, Role.CASHIER.name());
            ps.setString(5, "Кассир Иванов И.И.");
            ps.setBoolean(6, true);
            ps.executeUpdate();
        }
    }

    private static void seedBrandsIfEmpty(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM brands")) {
            rs.next();
            if (rs.getInt(1) > 0) {
                return;
            }
        }
        String[][] brands = {
                {"Nike", "USA"},
                {"Adidas", "Germany"},
                {"Zara", "Spain"},
                {"H&M", "Sweden"},
                {"Puma", "Germany"},
                {"Reebok", "USA"},
                {"Gucci", "Italy"},
                {"Levi's", "USA"}
        };
        String sql = "INSERT INTO brands (name, country) VALUES (?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String[] b : brands) {
                ps.setString(1, b[0]);
                ps.setString(2, b[1]);
                ps.executeUpdate();
            }
        }
    }

    private static void seedProductsIfEmpty(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM products")) {
            rs.next();
            if (rs.getInt(1) > 0) {
                return;
            }
        }
        long nike = getBrandId(conn, "Nike");
        long adidas = getBrandId(conn, "Adidas");
        long zara = getBrandId(conn, "Zara");
        long hm = getBrandId(conn, "H&M");
        long puma = getBrandId(conn, "Puma");
        long levis = getBrandId(conn, "Levi's");

        Object[][] products = {
                {"Air Max 90", nike, Category.SHOES, "Белый", "42", "12990.00", 15, "Классические кроссовки"},
                {"Air Max 90", nike, Category.SHOES, "Чёрный", "43", "12990.00", 10, "Классические кроссовки"},
                {"Air Force 1", nike, Category.SHOES, "Белый", "41", "10990.00", 20, "Легендарная модель"},
                {"Ultraboost 22", adidas, Category.SHOES, "Серый", "42", "15990.00", 8, "Беговые кроссовки"},
                {"Superstar", adidas, Category.SHOES, "Белый", "40", "8990.00", 25, "Классика"},
                {"Куртка зимняя", zara, Category.CLOTHES, "Чёрный", "M", "5990.00", 12, "Тёплая куртка"},
                {"Куртка зимняя", zara, Category.CLOTHES, "Синий", "L", "5990.00", 7, "Тёплая куртка"},
                {"Джинсы 501", levis, Category.CLOTHES, "Синий", "32", "7990.00", 18, "Классические джинсы"},
                {"Джинсы 501", levis, Category.CLOTHES, "Чёрный", "34", "7990.00", 14, "Классические джинсы"},
                {"Футболка Basic", hm, Category.CLOTHES, "Белый", "S", "999.00", 50, "Хлопок 100%"},
                {"Футболка Basic", hm, Category.CLOTHES, "Чёрный", "M", "999.00", 45, "Хлопок 100%"},
                {"Футболка Basic", hm, Category.CLOTHES, "Серый", "L", "999.00", 40, "Хлопок 100%"},
                {"Худи Essentials", puma, Category.CLOTHES, "Чёрный", "M", "3990.00", 22, "С капюшоном"},
                {"Худи Essentials", puma, Category.CLOTHES, "Серый", "L", "3990.00", 16, "С капюшоном"},
                {"RS-X", puma, Category.SHOES, "Мульти", "42", "11990.00", 9, "Кроссовки lifestyle"},
                {"Платье летнее", zara, Category.CLOTHES, "Красный", "S", "3490.00", 11, "Лёгкое платье"},
                {"Платье летнее", zara, Category.CLOTHES, "Зелёный", "M", "3490.00", 6, "Лёгкое платье"},
                {"Ботинки Chelsea", nike, Category.SHOES, "Коричневый", "43", "14990.00", 5, "Кожаные ботинки"},
                {"Свитшот", adidas, Category.CLOTHES, "Синий", "XL", "4490.00", 13, "Трикотаж"},
                {"Кроссовки Forum", adidas, Category.SHOES, "Белый", "44", "9990.00", 10, "Ретро стиль"}
        };

        String sql = """
                INSERT INTO products (name, brand_id, category, color, size_value, price, stock_quantity, description, active)
                VALUES (?,?,?,?,?,?,?,?,TRUE)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] p : products) {
                ps.setString(1, (String) p[0]);
                ps.setLong(2, (Long) p[1]);
                ps.setString(3, ((Category) p[2]).name());
                ps.setString(4, (String) p[3]);
                ps.setString(5, (String) p[4]);
                ps.setBigDecimal(6, new BigDecimal((String) p[5]));
                ps.setInt(7, (Integer) p[6]);
                ps.setString(8, (String) p[7]);
                ps.executeUpdate();
            }
        }
    }

    private static long getBrandId(Connection conn, String name) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM brands WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
                throw new DataAccessException("Brand not found: " + name);
            }
        }
    }
}
