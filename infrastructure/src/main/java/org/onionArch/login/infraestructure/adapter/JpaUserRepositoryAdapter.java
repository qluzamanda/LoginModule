package org.onionArch.login.infraestructure.adapter;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.domain.model.User;
import org.onionArch.login.domain.repository.UserRepository;
import org.onionArch.login.infraestructure.entity.UserEntity;
import org.onionArch.login.infraestructure.mapper.UserMapper;
import org.onionArch.login.infraestructure.repository.JpaUserRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Slf4j
@Repository
public class JpaUserRepositoryAdapter implements UserRepository {
    private final JpaUserRepository jpa;

    public JpaUserRepositoryAdapter(JpaUserRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        log.debug("Searching for user with username: {}", username);
        Optional<User> user = jpa.findByUsername(username)
                .map(UserMapper::toDomain);
        if (user.isEmpty()) {
            log.debug("User not found with username: {}", username);
        } else {
            log.debug("User found with username: {}", username);
        }
        return user;
    }

    @Override
    public User save(User user) {
        log.debug("Saving user with username: {}", user.getUsername());
        UserEntity entity = UserMapper.toEntity(user);
        User savedUser = UserMapper.toDomain(jpa.save(entity));
        log.debug("User saved successfully with username: {}", savedUser.getUsername());
        return savedUser;
    }
}
