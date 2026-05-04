package com.promoit.otp.config;

import com.promoit.otp.domain.DeliveryChannel;
import com.promoit.otp.util.Strings;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.Properties;

/**
 * Загружает настройки приложения из ресурсов, локальных переопределений и переменных окружения.
 */
public class AppConfig {
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final String serverHost;
    private final int serverPort;
    private final String tokenSecret;
    private final long tokenTtlMinutes;
    private final int defaultLength;
    private final int defaultTtlSeconds;
    private final int cleanupIntervalSeconds;
    private final Path outboxDir;

    public AppConfig(Properties props) {
        this.dbUrl = require(props, "db.url", "DB_URL", "jdbc:postgresql://localhost:5432/otp_service");
        this.dbUser = require(props, "db.user", "DB_USER", "otp_user");
        this.dbPassword = require(props, "db.password", "DB_PASSWORD", "otp_password");
        this.serverHost = require(props, "server.host", "SERVER_HOST", "0.0.0.0");
        this.serverPort = Integer.parseInt(require(props, "server.port", "SERVER_PORT", "8080"));
        this.tokenSecret = require(props, "security.token.secret", "TOKEN_SECRET", "change-me-in-production");
        this.tokenTtlMinutes = Long.parseLong(require(props, "security.token.ttlMinutes", "TOKEN_TTL_MINUTES", "60"));
        this.defaultLength = Integer.parseInt(require(props, "otp.defaultLength", "OTP_DEFAULT_LENGTH", "6"));
        this.defaultTtlSeconds = Integer.parseInt(require(props, "otp.defaultTtlSeconds", "OTP_DEFAULT_TTL_SECONDS", "300"));
        this.cleanupIntervalSeconds = Integer.parseInt(require(props, "otp.cleanupIntervalSeconds", "OTP_CLEANUP_INTERVAL_SECONDS", "60"));
        this.outboxDir = Paths.get(require(props, "delivery.outboxDir", "OUTBOX_DIR", "outbox"));
    }

    public static AppConfig load() {
        Properties properties = loadProperties("application.properties");
        return new AppConfig(properties);
    }

    public static Properties loadProperties(String resourceName) {
        Properties properties = new Properties();
        try {
            try (InputStream input = AppConfig.class.getClassLoader().getResourceAsStream(resourceName)) {
                if (input != null) {
                    properties.load(input);
                }
            }
            Path local = Paths.get(resourceName);
            if (Files.exists(local)) {
                try (InputStream input = Files.newInputStream(local)) {
                    Properties override = new Properties();
                    override.load(input);
                    properties.putAll(override);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load configuration: " + resourceName, e);
        }
        return properties;
    }

    private static String require(Properties props, String key, String envKey, String defaultValue) {
        String envValue = System.getenv(envKey);
        if (!Strings.isBlank(envValue)) {
            return envValue.trim();
        }
        String value = props.getProperty(key);
        if (Strings.isBlank(value)) {
            return Objects.requireNonNull(defaultValue);
        }
        return value.trim();
    }

    public String getDbUrl() {
        return dbUrl;
    }

    public String getDbUser() {
        return dbUser;
    }

    public String getDbPassword() {
        return dbPassword;
    }

    public String getServerHost() {
        return serverHost;
    }

    public int getServerPort() {
        return serverPort;
    }

    public String getTokenSecret() {
        return tokenSecret;
    }

    public long getTokenTtlMinutes() {
        return tokenTtlMinutes;
    }

    public int getDefaultLength() {
        return defaultLength;
    }

    public int getDefaultTtlSeconds() {
        return defaultTtlSeconds;
    }

    public int getCleanupIntervalSeconds() {
        return cleanupIntervalSeconds;
    }

    public Path getOutboxDir() {
        return outboxDir;
    }
}
