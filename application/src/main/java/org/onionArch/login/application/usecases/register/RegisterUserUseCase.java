package org.onionArch.login.application.usecases.register;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.application.dto.UserLoginDto;
import org.onionArch.login.domain.Exceptions.MissingFieldException;
import org.onionArch.login.domain.repository.UserRepository;
import org.onionArch.login.application.service.PasswordEncoder;
import org.onionArch.login.domain.Exceptions.UserAlreadyExistsException;
import org.onionArch.login.domain.model.User;

import java.util.UUID;

@Slf4j
public class RegisterUserUseCase implements RegisterUser {
    private final UserRepository userRepo;
    private final PasswordEncoder encoder;

    public RegisterUserUseCase(UserRepository userRepo, PasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.encoder = encoder;
    }

    public void register(UserLoginDto dto) {
        log.debug("Starting user registration process for username: {}", dto.username);

        if (dto.username == null || dto.username.isBlank()) {
            log.warn("Registration failed: username is required");
            throw new MissingFieldException("username required");
        }
        if (dto.password == null || dto.password.isBlank()) {
            log.warn("Registration failed: password is required");
            throw new MissingFieldException("password required");
        }

        if (userRepo.findByUsername(dto.username).isPresent()) {
            log.warn("Registration failed: user already exists with username: {}", dto.username);
            throw new UserAlreadyExistsException("User already exist: " + dto.username);
        }

        String passwordEncoded = encoder.encode(dto.password);

        User user = new User(UUID.randomUUID(), dto.username, passwordEncoded, dto.roles);

        userRepo.save(user);
        log.debug("User registered successfully with username: {}", dto.username);
    }
}
