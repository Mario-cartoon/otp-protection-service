package com.promoit.otp.domain;

import java.time.Instant;

/**
 * Сохранённый пользователь приложения с хешем пароля и флагом администратора.
 */
public class User {
    private final long id;
    private final String login;
    private final String passwordHash;
    private final boolean isAdmin;
    private final Instant createdAt;

    public User(long id, String login, String passwordHash, boolean isAdmin, Instant createdAt) {
        this.id = id;
        this.login = login;
        this.passwordHash = passwordHash;
        this.isAdmin = isAdmin;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isAdmin() {
        return isAdmin;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
