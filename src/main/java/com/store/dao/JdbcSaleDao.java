package com.store.dao;

import com.store.dto.BrandSalesRow;
import com.store.dto.SalesByDayRow;
import com.store.dto.TopProductRow;
import com.store.exception.DataAccessException;
import com.store.model.Sale;
import com.store.model.SaleItem;
import com.store.model.SaleStatus;
import com.store.util.DatabaseManager;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class JdbcSaleDao implements SaleDao {

    @Override
    public Sale insertSale(Connection conn, Sale sale) {
        String sql = "INSERT INTO sales (sale_date, user_id, total_amount, status, note) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, java.sql.Date.valueOf(sale.getSaleDate()));
            ps.setLong(2, sale.getUserId());
            ps.setBigDecimal(3, sale.getTotalAmount() != null ? sale.getTotalAmount() : BigDecimal.ZERO);
            ps.setString(4, sale.getStatus().name());
            ps.setString(5, sale.getNote());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    sale.setId(keys.getLong(1));
                }
            }
            return sale;
        } catch (SQLException e) {
            throw new DataAccessException("Error inserting sale", e);
        }
    }

    @Override
    public void insertSaleItem(Connection conn, SaleItem item) {
        String sql = "INSERT INTO sale_items (sale_id, product_id, quantity, unit_price) VALUES (?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, item.getSaleId());
            ps.setLong(2, item.getProductId());
            ps.setInt(3, item.getQuantity());
            ps.setBigDecimal(4, item.getUnitPrice());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    item.setId(keys.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error inserting sale item", e);
        }
    }

    @Override
    public Optional<Sale> findById(Long id) {
        try (Connection conn = DatabaseManager.getConnection()) {
            return selectSale(conn, id, "");
        } catch (SQLException e) {
            throw new DataAccessException("Error finding sale", e);
        }
    }

    @Override
    public Optional<Sale> findByIdForUpdate(Connection conn, Long id) {
        try {
            return selectSale(conn, id, " FOR UPDATE");
        } catch (SQLException e) {
            throw new DataAccessException("Error locking sale", e);
        }
    }

    private Optional<Sale> selectSale(Connection conn, Long id, String lockClause) throws SQLException {
        String sql = """
                SELECT s.id, s.sale_date, s.user_id, u.full_name, s.total_amount, s.status, s.note, s.created_at
                FROM sales s
                JOIN users u ON u.id = s.user_id
                WHERE s.id = ?
                """ + lockClause;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Sale sale = mapSale(rs);
                sale.setItems(loadItems(conn, id));
                return Optional.of(sale);
            }
        }
    }// найти продажу по id (при необходимости — с блокировкой строки), превратить строку в Sale,
    // догрузить её позиции SaleItem и вернуть Optional<Sale>

    private List<SaleItem> loadItems(Connection conn, Long saleId) throws SQLException {
        String sql = """
                SELECT si.id, si.sale_id, si.product_id, p.name AS product_name, b.name AS brand_name,
                       p.size_value, p.color, si.quantity, si.unit_price
                FROM sale_items si
                JOIN products p ON p.id = si.product_id
                JOIN brands b ON b.id = p.brand_id
                WHERE si.sale_id = ?
                """;
        List<SaleItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new SaleItem(
                            rs.getLong("id"),
                            rs.getLong("sale_id"),
                            rs.getLong("product_id"),
                            rs.getString("product_name"),
                            rs.getString("brand_name"),
                            rs.getString("size_value"),
                            rs.getString("color"),
                            rs.getInt("quantity"),
                            rs.getBigDecimal("unit_price")
                    ));
                }
            }
        }
        return items;
    }//Загружает все позиции (SaleItem) одной продажи по её saleId, присоединяя данные товара
    // и бренда, и возвращает их списком.



    @Override
    public List<Sale> findByDateRange(LocalDate from, LocalDate to, SaleStatus status) {
        StringBuilder sql = new StringBuilder("""
                SELECT s.id, s.sale_date, s.user_id, u.full_name, s.total_amount, s.status, s.note, s.created_at
                FROM sales s
                JOIN users u ON u.id = s.user_id
                WHERE s.sale_date >= ? AND s.sale_date <= ?
                """);
        if (status != null) {
            sql.append(" AND s.status = ?");
        }
        sql.append(" ORDER BY s.sale_date DESC, s.id DESC");

        List<Sale> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            if (status != null) {
                ps.setString(3, status.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Sale sale = mapSale(rs);
                    sale.setItems(loadItems(conn, sale.getId()));
                    list.add(sale);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error loading sales", e);
        }
        return list;
    }

    @Override
    public void updateStatus(Connection conn, Long saleId, SaleStatus status) {
        String sql = "UPDATE sales SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, saleId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating sale status", e);
        }
    }

    @Override
    public void updateTotal(Connection conn, Long saleId, BigDecimal total) {
        String sql = "UPDATE sales SET total_amount = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, total);
            ps.setLong(2, saleId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating sale total", e);
        }
    }

    @Override
    public List<SalesByDayRow> salesByDay(LocalDate from, LocalDate to) {
        String sql = """
                SELECT s.sale_date AS "day", COUNT(*) AS sales_count, COALESCE(SUM(s.total_amount), 0) AS total_sum
                FROM sales s
                WHERE s.status = 'COMPLETED' AND s.sale_date >= ? AND s.sale_date <= ?
                GROUP BY s.sale_date
                ORDER BY s.sale_date
                """;
        return query(sql, from, to, null, rs -> new SalesByDayRow(
                rs.getDate("day").toLocalDate(), rs.getLong("sales_count"), rs.getBigDecimal("total_sum")));
    }

    @Override
    public List<TopProductRow> topProducts(LocalDate from, LocalDate to, int limit) {
        String sql = """
                SELECT p.name AS product_name, b.name AS brand_name, SUM(si.quantity) AS qty_sold,
                       SUM(si.quantity * si.unit_price) AS revenue
                FROM sale_items si
                JOIN sales s ON s.id = si.sale_id
                JOIN products p ON p.id = si.product_id
                JOIN brands b ON b.id = p.brand_id
                WHERE s.status = 'COMPLETED' AND s.sale_date >= ? AND s.sale_date <= ?
                GROUP BY p.id, p.name, b.name
                ORDER BY qty_sold DESC
                LIMIT ?
                """;
        return query(sql, from, to, limit, rs -> new TopProductRow(rs.getString("product_name"),
                rs.getString("brand_name"), rs.getLong("qty_sold"), rs.getBigDecimal("revenue")));
    }

    @Override
    public List<BrandSalesRow> salesByBrand(LocalDate from, LocalDate to) {
        String sql = """
                SELECT b.name AS brand_name, SUM(si.quantity) AS qty_sold,
                       SUM(si.quantity * si.unit_price) AS revenue
                FROM sale_items si
                JOIN sales s ON s.id = si.sale_id
                JOIN products p ON p.id = si.product_id
                JOIN brands b ON b.id = p.brand_id
                WHERE s.status = 'COMPLETED' AND s.sale_date >= ? AND s.sale_date <= ?
                GROUP BY b.id, b.name
                HAVING SUM(si.quantity) > 0
                ORDER BY revenue DESC
                """;
        return query(sql, from, to, null, rs -> new BrandSalesRow(
                rs.getString("brand_name"), rs.getLong("qty_sold"), rs.getBigDecimal("revenue")));
    }

    @FunctionalInterface
    private interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }//Внутренний функциональный интерфейс RowMapper<T> объявляет один метод
    // map(ResultSet) → T, чтобы через лямбду превращать строку результата в объект нужного типа.



    private <T> List<T> query(String sql, LocalDate from, LocalDate to, Integer limit, RowMapper<T> mapper) {
        List<T> result = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            if (limit != null) {
                ps.setInt(3, limit);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapper.map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error running analytics query", e);
        }
        return result;
    }

    private Sale mapSale(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new Sale(
                rs.getLong("id"),
                rs.getDate("sale_date").toLocalDate(),
                rs.getLong("user_id"),
                rs.getString("full_name"),
                rs.getBigDecimal("total_amount"),
                SaleStatus.fromString(rs.getString("status")),
                rs.getString("note"),
                ts != null ? ts.toLocalDateTime() : LocalDateTime.now()
        );// строка бд -> объект
    }
}