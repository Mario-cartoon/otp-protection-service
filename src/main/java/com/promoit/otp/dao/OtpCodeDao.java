package com.promoit.otp.dao;

import com.promoit.otp.domain.DeliveryChannel;
import com.promoit.otp.domain.OtpCode;
import com.promoit.otp.domain.OtpStatus;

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
 * DAO для хранения OTP-кодов и обновления их статусов.
 */
public class OtpCodeDao {
    public OtpCode insert(Connection connection, long userId, String operationId, DeliveryChannel channel,
                           String codeHash, String codeSalt, Instant expiresAt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO otp_codes (user_id, operation_id, channel, code_hash, code_salt, status, expires_at)
                VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?)
                RETURNING id, created_at
                """)) {
            statement.setLong(1, userId);
            statement.setString(2, operationId);
            statement.setString(3, channel.name());
            statement.setString(4, codeHash);
            statement.setString(5, codeSalt);
            statement.setTimestamp(6, Timestamp.from(expiresAt));
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Unable to insert OTP code");
                }
                return new OtpCode(
                        rs.getLong("id"),
                        userId,
                        operationId,
                        channel,
                        codeHash,
                        codeSalt,
                        OtpStatus.ACTIVE,
                        rs.getTimestamp("created_at").toInstant(),
                        expiresAt,
                        null
                );
            }
        }
    }

    public Optional<OtpCode> findByIdForUpdate(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, user_id, operation_id, channel, code_hash, code_salt, status, created_at, expires_at, validated_at
                FROM otp_codes
                WHERE id = ?
                FOR UPDATE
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

    public int markExpired(Connection connection, Instant now) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE otp_codes
                SET status = 'EXPIRED'
                WHERE status = 'ACTIVE' AND expires_at <= ?;
                """)) {
            statement.setTimestamp(1, Timestamp.from(now));
            return statement.executeUpdate();
        }
    }

    public int markUsed(Connection connection, long id, Instant now) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE otp_codes
                SET status = 'USED', validated_at = ?
                WHERE id = ? AND status = 'ACTIVE'
                """)) {
            statement.setTimestamp(1, Timestamp.from(now));
            statement.setLong(2, id);
            return statement.executeUpdate();
        }
    }

    public int deleteByUserId(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                DELETE FROM otp_codes WHERE user_id = ?
                """)) {
            statement.setLong(1, userId);
            return statement.executeUpdate();
        }
    }

    public List<OtpCode> findByUserId(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, user_id, operation_id, channel, code_hash, code_salt, status, created_at, expires_at, validated_at
                FROM otp_codes
                WHERE user_id = ?
                ORDER BY id DESC
                """)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                List<OtpCode> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    private OtpCode map(ResultSet rs) throws SQLException {
        return new OtpCode(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("operation_id"),
                DeliveryChannel.valueOf(rs.getString("channel")),
                rs.getString("code_hash"),
                rs.getString("code_salt"),
                OtpStatus.valueOf(rs.getString("status")),
                toInstant(rs.getTimestamp("created_at")),
                toInstant(rs.getTimestamp("expires_at")),
                toInstant(rs.getTimestamp("validated_at"))
        );
    }

    private Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
