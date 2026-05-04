package com.promoit.otp.web;

import com.promoit.otp.domain.AuthenticatedUser;
import com.promoit.otp.domain.DeliveryChannel;
import com.promoit.otp.domain.OtpCode;
import com.promoit.otp.domain.OtpConfig;
import com.promoit.otp.domain.User;
import com.promoit.otp.security.TokenService;
import com.promoit.otp.service.AdminService;
import com.promoit.otp.service.AuthService;
import com.promoit.otp.service.OtpService;
import com.promoit.otp.util.JsonUtils;
import com.promoit.otp.util.Strings;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Направляет HTTP-запросы к сервисам аутентификации, администрирования и OTP.
 */
public class ApiDispatcher implements HttpHandler {
    private static final Logger LOG = Logger.getLogger(ApiDispatcher.class.getName());

    private final AuthService authService;
    private final AdminService adminService;
    private final OtpService otpService;
    private final TokenService tokenService;

    public ApiDispatcher(AuthService authService, AdminService adminService, OtpService otpService,
                         TokenService tokenService) {
        this.authService = authService;
        this.adminService = adminService;
        this.otpService = otpService;
        this.tokenService = tokenService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            URI uri = exchange.getRequestURI();
            String path = uri.getPath();
            if (!path.startsWith("/api/")) {
                sendJson(exchange, 404, Map.of("error", "Not found"));
                return;
            }

            if (path.equals("/api/auth/register") && "POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleRegister(exchange);
                return;
            }
            if (path.equals("/api/auth/login") && "POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleLogin(exchange);
                return;
            }
            if (path.equals("/api/admin/otp-config") && "PUT".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleUpdateConfig(exchange);
                return;
            }
            if (path.equals("/api/admin/users") && "GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleListUsers(exchange);
                return;
            }
            if (path.startsWith("/api/admin/users/") && "DELETE".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleDeleteUser(exchange);
                return;
            }
            if (path.equals("/api/otp/generate") && "POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleGenerateOtp(exchange);
                return;
            }
            if (path.equals("/api/otp/validate") && "POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleValidateOtp(exchange);
                return;
            }

            sendJson(exchange, 404, Map.of("error", "Unknown route"));
        } catch (SecurityException e) {
            sendJson(exchange, 403, Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, Map.of("error", e.getMessage()));
        } catch (Exception e) {
            LOG.severe("Request failed: " + e.getMessage());
            sendJson(exchange, 500, Map.of("error", "Internal server error"));
        } finally {
            exchange.close();
        }
    }

    private void handleRegister(HttpExchange exchange) throws IOException {
        Map<String, String> body = readJsonBody(exchange);
        String login = require(body, "login");
        String password = require(body, "password");
        boolean isAdmin = parseBoolean(body.getOrDefault("is_admin", "false"), "is_admin");
        User user = authService.register(login, password, isAdmin);
        sendJson(exchange, 201, userToJson(user));
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        Map<String, String> body = readJsonBody(exchange);
        String login = require(body, "login");
        String password = require(body, "password");
        String token = authService.login(login, password);
        sendJson(exchange, 200, Map.of("token", token));
    }

    private void handleUpdateConfig(HttpExchange exchange) throws IOException {
        AuthenticatedUser actor = requireAdmin(exchange);
        Map<String, String> body = readJsonBody(exchange);
        int codeLength = parseInt(body.getOrDefault("codeLength", "6"), "codeLength");
        int ttlSeconds = parseInt(body.getOrDefault("ttlSeconds", "300"), "ttlSeconds");
        int cleanupIntervalSeconds = parseInt(body.getOrDefault("cleanupIntervalSeconds", "60"), "cleanupIntervalSeconds");
        OtpConfig config = adminService.updateOtpConfig(codeLength, ttlSeconds, cleanupIntervalSeconds);
        sendJson(exchange, 200, configToJson(config));
    }

    private void handleListUsers(HttpExchange exchange) throws IOException {
        requireAdmin(exchange);
        List<User> users = adminService.listNonAdminUsers();
        sendJsonText(exchange, 200, JsonUtils.toJsonArray(users.stream().map(this::userToJson).toList()));
    }

    private void handleDeleteUser(HttpExchange exchange) throws IOException {
        requireAdmin(exchange);
        String[] parts = exchange.getRequestURI().getPath().split("/");
        long id = Long.parseLong(parts[parts.length - 1]);
        boolean deleted = adminService.deleteUser(id);
        sendJson(exchange, deleted ? 200 : 404, Map.of("deleted", deleted));
    }

    private void handleGenerateOtp(HttpExchange exchange) throws IOException {
        AuthenticatedUser actor = requireUser(exchange);
        Map<String, String> body = readJsonBody(exchange);
        long userId = parseLong(body.getOrDefault("userId", String.valueOf(actor.getId())), "userId");
        String operationId = require(body, "operationId");
        DeliveryChannel channel = DeliveryChannel.valueOf(body.getOrDefault("channel", "FILE").toUpperCase());
        String destination = body.getOrDefault("destination", "");
        OtpCode otpCode = otpService.generateOtp(actor, userId, operationId, channel, destination);
        sendJson(exchange, 201, otpToJson(otpCode));
    }

    private void handleValidateOtp(HttpExchange exchange) throws IOException {
        AuthenticatedUser actor = requireUser(exchange);
        Map<String, String> body = readJsonBody(exchange);
        long otpId = parseLong(require(body, "otpId"), "otpId");
        String code = require(body, "code");
        boolean valid = otpService.validateOtp(actor, otpId, code);
        sendJson(exchange, 200, Map.of("valid", valid));
    }

    private AuthenticatedUser requireUser(HttpExchange exchange) {
        String token = extractToken(exchange);
        return tokenService.verify(token);
    }

    private AuthenticatedUser requireAdmin(HttpExchange exchange) {
        AuthenticatedUser user = requireUser(exchange);
        if (!user.isAdmin()) {
            throw new SecurityException("Admin access required");
        }
        return user;
    }

    private String extractToken(HttpExchange exchange) {
        List<String> headers = exchange.getRequestHeaders().get("Authorization");
        if (headers == null || headers.isEmpty()) {
            throw new SecurityException("Authorization header is required");
        }
        String header = headers.get(0);
        if (!header.startsWith("Bearer ")) {
            throw new SecurityException("Bearer token is required");
        }
        return header.substring("Bearer ".length()).trim();
    }

    private Map<String, String> readJsonBody(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody()) {
            String body = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            return JsonUtils.parseObject(body);
        }
    }

    private void sendJson(HttpExchange exchange, int status, Map<String, ?> body) throws IOException {
        sendJsonText(exchange, status, JsonUtils.toJson(body));
    }

    private void sendJsonText(HttpExchange exchange, int status, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, payload.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(payload);
        }
    }

    private String require(Map<String, String> body, String key) {
        String value = body.get(key);
        if (Strings.isBlank(value)) {
            throw new IllegalArgumentException("Missing field: " + key);
        }
        return value.trim();
    }

    private int parseInt(String value, String key) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid integer for field: " + key);
        }
    }

    private long parseLong(String value, String key) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid long for field: " + key);
        }
    }

    private Map<String, Object> userToJson(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("login", user.getLogin());
        map.put("is_admin", user.isAdmin());
        map.put("createdAt", user.getCreatedAt().toString());
        return map;
    }

    private boolean parseBoolean(String value, String key) {
        if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
            return Boolean.parseBoolean(value);
        }
        throw new IllegalArgumentException("Invalid boolean for field: " + key);
    }

    private Map<String, Object> otpToJson(OtpCode otpCode) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", otpCode.getId());
        map.put("userId", otpCode.getUserId());
        map.put("operationId", otpCode.getOperationId());
        map.put("channel", otpCode.getChannel().name());
        map.put("status", otpCode.getStatus().name());
        map.put("createdAt", otpCode.getCreatedAt().toString());
        map.put("expiresAt", otpCode.getExpiresAt().toString());
        return map;
    }

    private Map<String, Object> configToJson(OtpConfig config) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", config.getId());
        map.put("codeLength", config.getCodeLength());
        map.put("ttlSeconds", config.getTtlSeconds());
        map.put("cleanupIntervalSeconds", config.getCleanupIntervalSeconds());
        map.put("updatedAt", config.getUpdatedAt().toString());
        return map;
    }
}
