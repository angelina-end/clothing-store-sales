package com.store.dao;

import com.store.dto.ProductFilter;
import com.store.exception.DataAccessException;
import com.store.model.Category;
import com.store.model.Product;
import com.store.util.DatabaseManager;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class JdbcProductDao implements ProductDao {

    private static final Set<String> ALLOWED_ORDER = Set.of(
            "name", "price", "stock_quantity", "brand_name", "color", "size_value"
    );//белый список допустимых полей сортировки.

    @Override
    public List<Product> findByFilter(ProductFilter filter) {
        StringBuilder sql = new StringBuilder("""
                SELECT p.id, p.name, p.brand_id, b.name AS brand_name, p.category,
                       p.color, p.size_value, p.price, p.stock_quantity, p.description,
                       p.active, p.created_at
                FROM products p
                JOIN brands b ON b.id = p.brand_id
                WHERE 1=1
                """);//Создаётся заготовка SQL-запроса для поиска товаров вместе с названием бренда
        // через соединение таблиц и заглушкой WHERE 1=1 для последующего добавления условий фильтра.
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, filter);

        String orderCol = ALLOWED_ORDER.contains(filter.orderBy()) ? filter.orderBy() : "name";
        if ("brand_name".equals(orderCol)) {
            orderCol = "b.name";
        } else {
            orderCol = "p." + orderCol;
        }
        sql.append(" ORDER BY ").append(orderCol).append(filter.ascending() ? " ASC" : " DESC");
        sql.append(" LIMIT ? OFFSET ?");
        params.add(filter.limit());
        params.add(filter.offset());
//выбирается безопасное поле сортировки, оно превращается в имя колонки, дописывается ORDER BY ... ASC/DESC
// и LIMIT ? OFFSET ?, а значения лимита и смещения кладутся в список параметров для последующей подстановки.

        List<Product> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            setParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error searching products", e);
        }
        return list;
    }

    private void appendFilters(StringBuilder sql, List<Object> params, ProductFilter filter) {
        if (filter.namePart() != null && !filter.namePart().isBlank()) {
            sql.append(" AND LOWER(p.name) LIKE ?");
            params.add("%" + filter.namePart().toLowerCase() + "%");
        }
        if (filter.brandId() != null) {
            sql.append(" AND p.brand_id = ?");
            params.add(filter.brandId());
        }
        if (filter.category() != null) {
            sql.append(" AND p.category = ?");
            params.add(filter.category().name());
        }
        if (filter.color() != null && !filter.color().isBlank()) {
            sql.append(" AND LOWER(p.color) LIKE ?");
            params.add("%" + filter.color().toLowerCase() + "%");
        }
        if (filter.sizeValue() != null && !filter.sizeValue().isBlank()) {
            sql.append(" AND p.size_value = ?");
            params.add(filter.sizeValue());
        }
        if (Boolean.TRUE.equals(filter.onlyInStock())) {
            sql.append(" AND p.stock_quantity > 0");
        }
        if (filter.onlyActive() == null || Boolean.TRUE.equals(filter.onlyActive())) {
            sql.append(" AND p.active = TRUE");
        }
    }

    //Метод добавляет в SQL-запрос условия `AND` для каждого заполненного поля фильтра
    //  и складывает соответствующие значения в список параметров для последующей подстановки.


    private void setParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object p = params.get(i);
            if (p instanceof String s) {
                ps.setString(i + 1, s);
            } else if (p instanceof Long l) {
                ps.setLong(i + 1, l);
            } else if (p instanceof Integer n) {
                ps.setInt(i + 1, n);
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }


    //Метод подставляет значения из списка параметров в соответствующие ? подготовленного
    // SQL-запроса, чтобы запрос можно было безопасно выполнить с переданными данными.


    @Override
    public Optional<Product> findById(Long id) {
        String sql = """
                SELECT p.id, p.name, p.brand_id, b.name AS brand_name, p.category,
                       p.color, p.size_value, p.price, p.stock_quantity, p.description,
                       p.active, p.created_at
                FROM products p
                JOIN brands b ON b.id = p.brand_id
                WHERE p.id = ?
                """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding product", e);
        }
    }

    @Override
    public Optional<Product> findByIdForUpdate(Connection conn, Long id) {
        String sql = """
                SELECT p.id, p.name, p.brand_id, b.name AS brand_name, p.category,
                       p.color, p.size_value, p.price, p.stock_quantity, p.description,
                       p.active, p.created_at
                FROM products p
                JOIN brands b ON b.id = p.brand_id
                WHERE p.id = ?
                FOR UPDATE
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error locking product for update", e);
        }
    }

    @Override
    public Product save(Product product) {
        String sql = """
                INSERT INTO products (name, brand_id, category, color, size_value, price, stock_quantity, description, active)
                VALUES (?,?,?,?,?,?,?,?,?)
                """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, product.getName());
            ps.setLong(2, product.getBrandId());
            ps.setString(3, product.getCategory().name());
            ps.setString(4, product.getColor());
            ps.setString(5, product.getSizeValue());
            ps.setBigDecimal(6, product.getPrice());
            ps.setInt(7, product.getStockQuantity());
            ps.setString(8, product.getDescription());
            ps.setBoolean(9, product.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    product.setId(keys.getLong(1));
                }
            }
            return product;
        } catch (SQLException e) {
            throw new DataAccessException("Error saving product", e);
        }
    }
    //вставить товар в БД, получить от БД его новый id, записать этот id в объект и вернуть объект.

    @Override
    public void update(Product product) {
        String sql = """
                UPDATE products SET name=?, brand_id=?, category=?, color=?, size_value=?,
                price=?, stock_quantity=?, description=?, active=? WHERE id=?
                """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, product.getName());
            ps.setLong(2, product.getBrandId());
            ps.setString(3, product.getCategory().name());
            ps.setString(4, product.getColor());
            ps.setString(5, product.getSizeValue());
            ps.setBigDecimal(6, product.getPrice());
            ps.setInt(7, product.getStockQuantity());
            ps.setString(8, product.getDescription());
            ps.setBoolean(9, product.isActive());
            ps.setLong(10, product.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating product", e);
        }
    }

    @Override
    public void deactivate(Long id) {
        String sql = "UPDATE products SET active = FALSE WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error deactivating product", e);
        }
    }

    @Override
    public void updateStock(Connection conn, Long productId, int newQuantity) {
        String sql = "UPDATE products SET stock_quantity = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newQuantity);
            ps.setLong(2, productId);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new DataAccessException("Product not found for stock update: " + productId);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating stock", e);
        }
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new Product(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getLong("brand_id"),
                rs.getString("brand_name"),
                Category.fromString(rs.getString("category")),
                rs.getString("color"),
                rs.getString("size_value"),
                rs.getBigDecimal("price"),
                rs.getInt("stock_quantity"),
                rs.getString("description"),
                rs.getBoolean("active"),
                ts != null ? ts.toLocalDateTime() : LocalDateTime.now()
        );
    }
}
