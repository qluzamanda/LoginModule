package org.onionArch.login.application.usecases.login;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.application.dto.AuthenticatedUserDto;
import org.onionArch.login.application.dto.UserLoginDto;
import org.onionArch.login.domain.model.User;
import org.onionArch.login.domain.repository.UserRepository;
import org.onionArch.login.application.service.PasswordEncoder;
import org.onionArch.login.domain.Exceptions.AuthenticationFailedException;

import java.util.Optional;

@Slf4j
public class LoginUserUseCase implements LoginUser{
    private final UserRepository userRepo;
    private final PasswordEncoder encoder;

    public LoginUserUseCase(UserRepository userRepo, PasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.encoder = encoder;
    }

    public AuthenticatedUserDto authenticate(UserLoginDto dto) {
        log.debug("Starting authentication process for username: {}", dto.username);

        if (dto.username == null || dto.username.isBlank()) {
            log.warn("Authentication failed: username is required");
            throw new IllegalArgumentException("username required");
        }
        if (dto.password == null || dto.password.isBlank()) {
            log.warn("Authentication failed: password is required");
            throw new IllegalArgumentException("password required");
        }

        Optional<User> userOpt = userRepo.findByUsername(dto.username);
        User user = userOpt.orElseThrow(() -> {
            log.warn("Authentication failed: invalid credentials for username: {}", dto.username);
            return new AuthenticationFailedException("Invalid Credentials");
        });

        boolean ok = encoder.verify(encoder.encode(dto.password), user.getPasswordHash());
        if (!ok) {
            log.warn("Authentication failed: password verification failed for username: {}", dto.username);
            throw new AuthenticationFailedException("Invalid Credentials");
        }

        log.debug("User authenticated successfully: {}", dto.username);
        return new AuthenticatedUserDto(user.getId(), user.getUsername(), user.roles());
    }
}
