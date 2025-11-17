package org.onionArch.login.application.usecases.loadUser;

import org.onionArch.login.domain.model.User;

public interface LoadUser {
    public User load(String username);
    public boolean existsByUsername(String username);
}
