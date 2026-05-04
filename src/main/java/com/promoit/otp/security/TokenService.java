package com.promoit.otp.security;

import com.promoit.otp.domain.AuthenticatedUser;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Создаёт и проверяет подписанные токены аутентификации с ограниченным временем жизни.
 */
public class TokenService {
    private final byte[] secret;
    private final long ttlMillis;
    private final Clock clock;

    public TokenService(String secret, long ttlMinutes) {
        this(secret, ttlMinutes, Clock.systemUTC());
    }

    public TokenService(String secret, long ttlMinutes, Clock clock) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlMillis = ttlMinutes * 60_000L;
        this.clock = clock;
    }

    public String createToken(AuthenticatedUser user) {
        long expiresAt = clock.millis() + ttlMillis;
        String payload = user.getId() + ":" + user.getLogin() + ":" + user.isAdmin() + ":" + expiresAt;
        String payloadPart = base64Url(payload.getBytes(StandardCharsets.UTF_8));
        String signaturePart = base64Url(sign(payload));
        return payloadPart + "." + signaturePart;
    }

    public AuthenticatedUser verify(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token is missing");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid token format");
        }
        String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        byte[] expectedSignature = sign(payload);
        byte[] actualSignature = Base64.getUrlDecoder().decode(parts[1]);
        if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
            throw new IllegalArgumentException("Invalid token signature");
        }

        String[] payloadParts = payload.split(":", 4);
        if (payloadParts.length != 4) {
            throw new IllegalArgumentException("Invalid token payload");
        }

        long userId = Long.parseLong(payloadParts[0]);
        String login = payloadParts[1];
        boolean isAdmin = Boolean.parseBoolean(payloadParts[2]);
        long expiresAt = Long.parseLong(payloadParts[3]);
        if (clock.millis() > expiresAt) {
            throw new IllegalArgumentException("Token has expired");
        }
        return new AuthenticatedUser(userId, login, isAdmin);
    }

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to sign token", e);
        }
    }

    private String base64Url(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }
}
