package com.store.dao;

import com.store.exception.DataAccessException;
import com.store.model.Brand;
import com.store.util.DatabaseManager;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcBrandDao implements BrandDao {

    @Override
    public List<Brand> findAll() {
        String sql = "SELECT id, name, country, created_at FROM brands ORDER BY name";
        List<Brand> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error loading brands", e);
        }
        return list;
    }

    @Override
    public Optional<Brand> findById(Long id) {
        String sql = "SELECT id, name, country, created_at FROM brands WHERE id = ?";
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
            throw new DataAccessException("Error finding brand", e);
        }
    }

    private Brand mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new Brand(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("country"),
                ts != null ? ts.toLocalDateTime() : LocalDateTime.now()
        );
    }
}
