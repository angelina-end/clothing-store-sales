package com.store.dao;

import com.store.exception.DataAccessException;
import com.store.model.Role;
import com.store.model.User;
import com.store.util.DatabaseManager;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;

public class JdbcUserDao implements UserDao {

    @Override
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT id, username, password_hash, salt, role, full_name, active, created_at FROM users WHERE username = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding user by username", e);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new User(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("salt"),
                Role.fromString(rs.getString("role")),
                rs.getString("full_name"),
                rs.getBoolean("active"),
                ts != null ? ts.toLocalDateTime() : LocalDateTime.now()
        );
    }
}
