package com.promoit.otp.db;

import com.promoit.otp.config.AppConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Statement;

/**
 * Создаёт и мигрирует схему базы данных при старте приложения.
 */
public class DatabaseInitializer {
    private final ConnectionFactory connectionFactory;
    private final AppConfig config;

    public DatabaseInitializer(ConnectionFactory connectionFactory, AppConfig config) {
        this.connectionFactory = connectionFactory;
        this.config = config;
    }

    public void initialize() {
        String sql = loadSchema();
        try (Connection connection = connectionFactory.open(); Statement statement = connection.createStatement()) {
            migrateUsersTable(connection);
            for (String part : sql.split(";")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    statement.execute(trimmed);
                }
            }
            ensureDefaultConfig(connection);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize database", e);
        }
    }

    private void migrateUsersTable(Connection connection) throws Exception {
        if (!tableExists(connection, "users")) {
            return;
        }

        boolean hasIsAdmin = columnExists(connection, "users", "is_admin");
        boolean hasRole = columnExists(connection, "users", "role");

        try (Statement statement = connection.createStatement()) {
            if (!hasIsAdmin) {
                statement.execute("ALTER TABLE users ADD COLUMN is_admin BOOLEAN");
            }
            if (hasRole) {
                statement.execute("""
                        UPDATE users
                        SET is_admin = CASE WHEN role = 'ADMIN' THEN TRUE ELSE FALSE END
                        """);
            }
            statement.execute("UPDATE users SET is_admin = COALESCE(is_admin, FALSE)");
            statement.execute("ALTER TABLE users ALTER COLUMN is_admin SET DEFAULT FALSE");
            statement.execute("ALTER TABLE users ALTER COLUMN is_admin SET NOT NULL");
            statement.execute("DROP INDEX IF EXISTS ux_users_single_admin");
            statement.execute("""
                    CREATE UNIQUE INDEX IF NOT EXISTS ux_users_single_admin
                    ON users (is_admin)
                    WHERE is_admin = TRUE
                    """);
            if (hasRole) {
                statement.execute("ALTER TABLE users DROP COLUMN role");
            }
        }
    }

    private boolean tableExists(Connection connection, String tableName) throws Exception {
        DatabaseMetaData metaData = connection.getMetaData();
        try (var rs = metaData.getTables(null, null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private boolean columnExists(Connection connection, String tableName, String columnName) throws Exception {
        DatabaseMetaData metaData = connection.getMetaData();
        try (var rs = metaData.getColumns(null, null, tableName, columnName)) {
            return rs.next();
        }
    }

    private void ensureDefaultConfig(Connection connection) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO otp_config (id, code_length, ttl_seconds, cleanup_interval_seconds)
                    VALUES (1, %d, %d, %d)
                    ON CONFLICT (id) DO NOTHING
                    """.formatted(config.getDefaultLength(), config.getDefaultTtlSeconds(),
                    config.getCleanupIntervalSeconds()));
        }
    }

    private String loadSchema() {
        try (InputStream input = DatabaseInitializer.class.getClassLoader().getResourceAsStream("schema.sql")) {
            if (input == null) {
                throw new IllegalStateException("schema.sql not found");
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load schema", e);
        }
    }
}
