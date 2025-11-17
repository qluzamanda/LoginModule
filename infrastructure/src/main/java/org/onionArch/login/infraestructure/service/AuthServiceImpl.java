package org.onionArch.login.infraestructure.service;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.application.dto.AuthenticatedUserDto;
import org.onionArch.login.application.dto.UserLoginDto;
import org.onionArch.login.application.usecases.loadUser.LoadUser;
import org.onionArch.login.application.usecases.login.LoginUser;
import org.onionArch.login.application.usecases.register.RegisterUser;
import org.onionArch.login.domain.model.User;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    private final LoadUser loadUser;
    private final LoginUser loginUser;
    private final RegisterUser registerUser;

    public AuthServiceImpl(LoadUser loadUser, LoginUser loginUser, RegisterUser registerUser) {
        this.loadUser = loadUser;
        this.loginUser = loginUser;
        this.registerUser = registerUser;
    }

    @Override
    public User load(String username) {
        log.debug("Loading user: {}", username);
        return loadUser.load(username);
    }

    @Override
    public boolean existsByUsername(String username) {
        log.debug("Checking if user exists: {}", username);
        return loadUser.existsByUsername(username);
    }

    @Override
    public AuthenticatedUserDto authenticate(UserLoginDto dto) {
        log.debug("Authenticating user: {}", dto.username);
        return loginUser.authenticate(dto);
    }

    @Override
    public void register(UserLoginDto dto) {
        log.debug("Registering new user: {}", dto.username);
        registerUser.register(dto);
    }
}
