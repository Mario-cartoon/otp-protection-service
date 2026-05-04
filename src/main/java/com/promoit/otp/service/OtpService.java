package com.promoit.otp.service;

import com.promoit.otp.dao.OtpCodeDao;
import com.promoit.otp.dao.OtpConfigDao;
import com.promoit.otp.dao.UserDao;
import com.promoit.otp.db.ConnectionFactory;
import com.promoit.otp.domain.AuthenticatedUser;
import com.promoit.otp.domain.DeliveryChannel;
import com.promoit.otp.domain.OtpCode;
import com.promoit.otp.domain.OtpConfig;
import com.promoit.otp.domain.OtpStatus;
import com.promoit.otp.domain.User;

import java.sql.Connection;
import java.sql.SQLException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * Реализует генерацию, проверку и просрочку OTP-кодов.
 */
public class OtpService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ConnectionFactory connectionFactory;
    private final UserDao userDao;
    private final OtpConfigDao otpConfigDao;
    private final OtpCodeDao otpCodeDao;
    private final OtpCodeGenerator codeGenerator;
    private final OtpDeliveryService deliveryService;

    public OtpService(ConnectionFactory connectionFactory, UserDao userDao, OtpConfigDao otpConfigDao,
                      OtpCodeDao otpCodeDao, OtpCodeGenerator codeGenerator, OtpDeliveryService deliveryService) {
        this.connectionFactory = connectionFactory;
        this.userDao = userDao;
        this.otpConfigDao = otpConfigDao;
        this.otpCodeDao = otpCodeDao;
        this.codeGenerator = codeGenerator;
        this.deliveryService = deliveryService;
    }

    public OtpCode generateOtp(AuthenticatedUser actor, long userId, String operationId, DeliveryChannel channel,
                               String destination) {
        ensureAllowed(actor, userId);
        try (Connection connection = connectionFactory.open()) {
            connection.setAutoCommit(false);
            User targetUser = userDao.findById(connection, userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));
            OtpConfig config = otpConfigDao.findCurrent(connection)
                    .orElseThrow(() -> new IllegalStateException("OTP config not found"));
            String code = codeGenerator.generate(config.getCodeLength());
            String salt = randomSalt();
            String codeHash = hash(code, salt);
            Instant expiresAt = Instant.now().plusSeconds(config.getTtlSeconds());
            OtpCode otpCode = otpCodeDao.insert(connection, targetUser.getId(), operationId, channel, codeHash, salt, expiresAt);
            connection.commit();
            deliveryService.send(channel, destination, code, operationId);
            return otpCode;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to generate OTP code", e);
        }
    }

    public boolean validateOtp(AuthenticatedUser actor, long otpId, String code) {
        try (Connection connection = connectionFactory.open()) {
            connection.setAutoCommit(false);
            Optional<OtpCode> found = otpCodeDao.findByIdForUpdate(connection, otpId);
            if (found.isEmpty()) {
                throw new IllegalArgumentException("OTP code not found");
            }
            OtpCode otpCode = found.get();
            ensureAllowed(actor, otpCode.getUserId());
            if (otpCode.getStatus() == OtpStatus.EXPIRED || !otpCode.getExpiresAt().isAfter(Instant.now())) {
                otpCodeDao.markExpired(connection, Instant.now());
                connection.commit();
                return false;
            }
            String expectedHash = hash(code, otpCode.getCodeSalt());
            if (!expectedHash.equals(otpCode.getCodeHash())) {
                connection.commit();
                return false;
            }
            boolean updated = otpCodeDao.markUsed(connection, otpId, Instant.now()) > 0;
            connection.commit();
            return updated;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to validate OTP code", e);
        }
    }

    public int expireDueCodes() {
        try (Connection connection = connectionFactory.open()) {
            return otpCodeDao.markExpired(connection, Instant.now());
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to expire OTP codes", e);
        }
    }

    private void ensureAllowed(AuthenticatedUser actor, long userId) {
        if (!actor.isAdmin() && actor.getId() != userId) {
            throw new SecurityException("Access denied");
        }
    }

    private String hash(String code, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest((code + ":" + salt).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashed);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to hash OTP code", e);
        }
    }

    private String randomSalt() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
