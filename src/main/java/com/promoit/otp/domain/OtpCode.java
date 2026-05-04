package com.promoit.otp.domain;

import java.time.Instant;

/**
 * Сохранённый OTP-код с хешем, солью, статусом и временными метками.
 */
public class OtpCode {
    private final long id;
    private final long userId;
    private final String operationId;
    private final DeliveryChannel channel;
    private final String codeHash;
    private final String codeSalt;
    private final OtpStatus status;
    private final Instant createdAt;
    private final Instant expiresAt;
    private final Instant validatedAt;

    public OtpCode(long id, long userId, String operationId, DeliveryChannel channel, String codeHash,
                   String codeSalt, OtpStatus status, Instant createdAt, Instant expiresAt, Instant validatedAt) {
        this.id = id;
        this.userId = userId;
        this.operationId = operationId;
        this.channel = channel;
        this.codeHash = codeHash;
        this.codeSalt = codeSalt;
        this.status = status;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.validatedAt = validatedAt;
    }

    public long getId() {
        return id;
    }

    public long getUserId() {
        return userId;
    }

    public String getOperationId() {
        return operationId;
    }

    public DeliveryChannel getChannel() {
        return channel;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public String getCodeSalt() {
        return codeSalt;
    }

    public OtpStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getValidatedAt() {
        return validatedAt;
    }
}
