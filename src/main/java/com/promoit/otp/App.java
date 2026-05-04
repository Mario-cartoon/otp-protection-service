package com.promoit.otp;

import com.promoit.otp.config.AppConfig;
import com.promoit.otp.dao.OtpCodeDao;
import com.promoit.otp.dao.OtpConfigDao;
import com.promoit.otp.dao.UserDao;
import com.promoit.otp.db.ConnectionFactory;
import com.promoit.otp.db.DatabaseInitializer;
import com.promoit.otp.security.PasswordHasher;
import com.promoit.otp.security.TokenService;
import com.promoit.otp.service.AdminService;
import com.promoit.otp.service.AuthService;
import com.promoit.otp.service.CleanupScheduler;
import com.promoit.otp.service.OtpCodeGenerator;
import com.promoit.otp.service.OtpDeliveryService;
import com.promoit.otp.service.OtpService;
import com.promoit.otp.web.DocsHandler;
import com.promoit.otp.web.ApiDispatcher;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Точка входа приложения, которая связывает конфигурацию, сервисы и HTTP-обработчики.
 */
public class App {
    private static final Logger LOG = Logger.getLogger(App.class.getName());

    public static void main(String[] args) throws Exception {
        configureLogging();

        AppConfig config = AppConfig.load();
        var smppProperties = AppConfig.loadProperties("sms.properties");
        ConnectionFactory connectionFactory = new ConnectionFactory(config);
        new DatabaseInitializer(connectionFactory, config).initialize();

        UserDao userDao = new UserDao();
        OtpConfigDao otpConfigDao = new OtpConfigDao();
        OtpCodeDao otpCodeDao = new OtpCodeDao();
        PasswordHasher passwordHasher = new PasswordHasher();
        TokenService tokenService = new TokenService(config.getTokenSecret(), config.getTokenTtlMinutes());
        OtpDeliveryService deliveryService = new OtpDeliveryService(config.getOutboxDir(), smppProperties);
        OtpCodeGenerator codeGenerator = new OtpCodeGenerator();
        AuthService authService = new AuthService(connectionFactory, userDao, passwordHasher, tokenService);
        AdminService adminService = new AdminService(connectionFactory, userDao, otpConfigDao, otpCodeDao);
        OtpService otpService = new OtpService(connectionFactory, userDao, otpConfigDao, otpCodeDao, codeGenerator, deliveryService);
        CleanupScheduler scheduler = new CleanupScheduler();
        scheduler.start(otpService, config.getCleanupIntervalSeconds());

        HttpServer server = HttpServer.create(new InetSocketAddress(config.getServerHost(), config.getServerPort()), 0);
        server.createContext("/", new DocsHandler());
        server.createContext("/api", new ApiDispatcher(authService, adminService, otpService, tokenService));
        server.createContext("/health", exchange -> {
            byte[] payload = "{\"status\":\"ok\"}".getBytes();
            exchange.sendResponseHeaders(200, payload.length);
            try (var out = exchange.getResponseBody()) {
                out.write(payload);
            } finally {
                exchange.close();
            }
        });
        server.setExecutor(Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors()));
        server.start();

        LOG.info(() -> "OTP protection service started on http://" + config.getServerHost() + ":" + config.getServerPort());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOG.info("Shutting down OTP protection service");
            scheduler.close();
            server.stop(0);
        }));
    }

    private static void configureLogging() {
        try {
            Logger root = Logger.getLogger("");
            for (Handler handler : root.getHandlers()) {
                root.removeHandler(handler);
            }
            root.setLevel(Level.INFO);

            Handler console = new java.util.logging.ConsoleHandler();
            console.setLevel(Level.INFO);
            console.setFormatter(new SimpleFormatter());
            root.addHandler(console);

            Path logDir = Path.of("logs");
            Files.createDirectories(logDir);
            FileHandler fileHandler = new FileHandler(logDir.resolve("otp-service.log").toString(), true);
            fileHandler.setFormatter(new SimpleFormatter());
            fileHandler.setLevel(Level.INFO);
            root.addHandler(fileHandler);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to configure logging", e);
        }
    }
}
