package com.promoit.otp.service;

import com.promoit.otp.dao.OtpCodeDao;
import com.promoit.otp.dao.OtpConfigDao;
import com.promoit.otp.dao.UserDao;
import com.promoit.otp.db.ConnectionFactory;
import com.promoit.otp.domain.OtpConfig;
import com.promoit.otp.domain.User;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Содержит административные операции над пользователями и настройками OTP.
 */
public class AdminService {
    private final ConnectionFactory connectionFactory;
    private final UserDao userDao;
    private final OtpConfigDao otpConfigDao;
    private final OtpCodeDao otpCodeDao;

    public AdminService(ConnectionFactory connectionFactory, UserDao userDao, OtpConfigDao otpConfigDao,
                        OtpCodeDao otpCodeDao) {
        this.connectionFactory = connectionFactory;
        this.userDao = userDao;
        this.otpConfigDao = otpConfigDao;
        this.otpCodeDao = otpCodeDao;
    }

    public OtpConfig updateOtpConfig(int codeLength, int ttlSeconds, int cleanupIntervalSeconds) {
        try (Connection connection = connectionFactory.open()) {
            return otpConfigDao.upsert(connection, codeLength, ttlSeconds, cleanupIntervalSeconds);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update OTP config", e);
        }
    }

    public List<User> listNonAdminUsers() {
        try (Connection connection = connectionFactory.open()) {
            return userDao.findAllNonAdmins(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to list users", e);
        }
    }

    public boolean deleteUser(long id) {
        try (Connection connection = connectionFactory.open()) {
            connection.setAutoCommit(false);
            otpCodeDao.deleteByUserId(connection, id);
            boolean deleted = userDao.deleteById(connection, id);
            connection.commit();
            return deleted;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to delete user", e);
        }
    }
}
