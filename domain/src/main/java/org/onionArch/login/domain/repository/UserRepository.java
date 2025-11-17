package org.onionArch.login.domain.repository;

import org.onionArch.login.domain.model.User;

import java.util.Optional;

public interface UserRepository {
    Optional<User> findByUsername(String username);
    User save(User user);
}
