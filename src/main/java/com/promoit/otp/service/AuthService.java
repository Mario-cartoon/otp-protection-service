package com.promoit.otp.service;

import com.promoit.otp.dao.UserDao;
import com.promoit.otp.db.ConnectionFactory;
import com.promoit.otp.domain.AuthenticatedUser;
import com.promoit.otp.domain.User;
import com.promoit.otp.security.PasswordHasher;
import com.promoit.otp.security.TokenService;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Обрабатывает сценарии регистрации и аутентификации пользователей.
 */
public class AuthService {
    private final ConnectionFactory connectionFactory;
    private final UserDao userDao;
    private final PasswordHasher passwordHasher;
    private final TokenService tokenService;

    public AuthService(ConnectionFactory connectionFactory, UserDao userDao, PasswordHasher passwordHasher,
                       TokenService tokenService) {
        this.connectionFactory = connectionFactory;
        this.userDao = userDao;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
    }

    public User register(String login, String password, boolean isAdmin) {
        try (Connection connection = connectionFactory.open()) {
            connection.setAutoCommit(false);
            if (isAdmin && userDao.countAdmins(connection) > 0) {
                throw new IllegalArgumentException("Only one admin is allowed");
            }
            if (userDao.findByLogin(connection, login).isPresent()) {
                throw new IllegalArgumentException("User already exists");
            }
            User user = userDao.insert(connection, login, passwordHasher.hash(password), isAdmin);
            connection.commit();
            return user;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to register user", e);
        }
    }

    public String login(String login, String password) {
        try (Connection connection = connectionFactory.open()) {
            User user = userDao.findByLogin(connection, login)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid login or password"));
            if (!passwordHasher.verify(password, user.getPasswordHash())) {
                throw new IllegalArgumentException("Invalid login or password");
            }
            return tokenService.createToken(new AuthenticatedUser(user.getId(), user.getLogin(), user.isAdmin()));
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to login user", e);
        }
    }
}
