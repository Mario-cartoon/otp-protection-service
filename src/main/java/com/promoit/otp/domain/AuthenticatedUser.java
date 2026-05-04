package com.promoit.otp.domain;

/**
 * Представляет текущего аутентифицированного пользователя, извлечённого из токена.
 */
public class AuthenticatedUser {
    private final long id;
    private final String login;
    private final boolean isAdmin;

    public AuthenticatedUser(long id, String login, boolean isAdmin) {
        this.id = id;
        this.login = login;
        this.isAdmin = isAdmin;
    }

    public long getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public boolean isAdmin() {
        return isAdmin;
    }
}
