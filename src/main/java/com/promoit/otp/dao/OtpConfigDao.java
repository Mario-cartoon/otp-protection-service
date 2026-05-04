package com.promoit.otp.dao;

import com.promoit.otp.domain.OtpConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

/**
 * DAO для единственной строки конфигурации OTP.
 */
public class OtpConfigDao {
    public Optional<OtpConfig> findCurrent(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, code_length, ttl_seconds, cleanup_interval_seconds, updated_at
                FROM otp_config
                WHERE id = 1
                """)) {
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        }
    }

    public OtpConfig upsert(Connection connection, int codeLength, int ttlSeconds, int cleanupIntervalSeconds) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO otp_config (id, code_length, ttl_seconds, cleanup_interval_seconds, updated_at)
                VALUES (1, ?, ?, ?, NOW())
                ON CONFLICT (id) DO UPDATE SET
                    code_length = EXCLUDED.code_length,
                    ttl_seconds = EXCLUDED.ttl_seconds,
                    cleanup_interval_seconds = EXCLUDED.cleanup_interval_seconds,
                    updated_at = NOW()
                RETURNING id, code_length, ttl_seconds, cleanup_interval_seconds, updated_at
                """)) {
            statement.setInt(1, codeLength);
            statement.setInt(2, ttlSeconds);
            statement.setInt(3, cleanupIntervalSeconds);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Unable to update OTP config");
                }
                return map(rs);
            }
        }
    }

    private OtpConfig map(ResultSet rs) throws SQLException {
        return new OtpConfig(
                (short) rs.getInt("id"),
                rs.getInt("code_length"),
                rs.getInt("ttl_seconds"),
                rs.getInt("cleanup_interval_seconds"),
                toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
