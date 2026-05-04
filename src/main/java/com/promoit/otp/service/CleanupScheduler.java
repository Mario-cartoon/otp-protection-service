package com.promoit.otp.service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Периодически помечает устаревшие OTP-коды как просроченные.
 */
public class CleanupScheduler implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(CleanupScheduler.class.getName());

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();

    public void start(OtpService otpService, int intervalSeconds) {
        executor.scheduleAtFixedRate(() -> {
            try {
                int expired = otpService.expireDueCodes();
                LOG.info(() -> "Expired OTP codes: " + expired);
            } catch (Exception e) {
                LOG.severe("OTP cleanup failed: " + e.getMessage());
            }
        }, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
