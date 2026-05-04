package com.promoit.otp.domain;

import java.time.Instant;

/**
 * Конфигурация OTP, хранящаяся в базе данных.
 */
public class OtpConfig {
    private final short id;
    private final int codeLength;
    private final int ttlSeconds;
    private final int cleanupIntervalSeconds;
    private final Instant updatedAt;

    public OtpConfig(short id, int codeLength, int ttlSeconds, int cleanupIntervalSeconds, Instant updatedAt) {
        this.id = id;
        this.codeLength = codeLength;
        this.ttlSeconds = ttlSeconds;
        this.cleanupIntervalSeconds = cleanupIntervalSeconds;
        this.updatedAt = updatedAt;
    }

    public short getId() {
        return id;
    }

    public int getCodeLength() {
        return codeLength;
    }

    public int getTtlSeconds() {
        return ttlSeconds;
    }

    public int getCleanupIntervalSeconds() {
        return cleanupIntervalSeconds;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
