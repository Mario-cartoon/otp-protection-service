package com.promoit.otp.dao;

import com.promoit.otp.domain.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO для записей пользователей и поиска администратора.
 */
public class UserDao {
    public User insert(Connection connection, String login, String passwordHash, boolean isAdmin) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO users (login, password_hash, is_admin)
                VALUES (?, ?, ?)
                RETURNING id, created_at
                """)) {
            statement.setString(1, login);
            statement.setString(2, passwordHash);
            statement.setBoolean(3, isAdmin);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Unable to insert user");
                }
                return new User(rs.getLong("id"), login, passwordHash, isAdmin, rs.getTimestamp("created_at").toInstant());
            }
        }
    }

    public Optional<User> findByLogin(Connection connection, String login) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, login, password_hash, is_admin, created_at
                FROM users
                WHERE login = ?
                """)) {
            statement.setString(1, login);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        }
    }

    public Optional<User> findById(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, login, password_hash, is_admin, created_at
                FROM users
                WHERE id = ?
                """)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        }
    }

    public List<User> findAllNonAdmins(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, login, password_hash, is_admin, created_at
                FROM users
                WHERE is_admin = FALSE
                ORDER BY id
                """)) {
            try (ResultSet rs = statement.executeQuery()) {
                List<User> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    public int countAdmins(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT COUNT(*) AS total
                FROM users
                WHERE is_admin = TRUE
                """)) {
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt("total");
            }
        }
    }

    public boolean deleteById(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM users WHERE id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(
                rs.getLong("id"),
                rs.getString("login"),
                rs.getString("password_hash"),
                rs.getBoolean("is_admin"),
                toInstant(rs.getTimestamp("created_at"))
        );
    }

    private Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
