package com.promoit.otp.service;

import java.security.SecureRandom;

/**
 * Генерирует числовые OTP-коды заданной длины.
 */
public class OtpCodeGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();

    public String generate(int length) {
        if (length < 4 || length > 12) {
            throw new IllegalArgumentException("OTP length must be between 4 and 12");
        }
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(RANDOM.nextInt(10));
        }
        return builder.toString();
    }
}
