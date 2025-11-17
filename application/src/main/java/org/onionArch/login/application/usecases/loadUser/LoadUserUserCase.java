package org.onionArch.login.application.usecases.loadUser;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.domain.Exceptions.UserNotFoundException;
import org.onionArch.login.domain.model.User;
import org.onionArch.login.domain.repository.UserRepository;

@Slf4j
public class LoadUserUserCase implements LoadUser {
    private final UserRepository userRepository;

    public LoadUserUserCase(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public User load(String username) {
        log.debug("Loading user by username: {}", username);
        return userRepository.findByUsername(username).orElseThrow(() -> {
            log.warn("User not found with username: {}", username);
            return new UserNotFoundException("User not found");
        });
    }
    @Override
    public boolean existsByUsername(String username) {
        log.debug("Checking if user exists by username: {}", username);
        boolean exists = userRepository.findByUsername(username).isPresent();
        log.debug("User exists result for username {}: {}", username, exists);
        return exists;
    }
}
