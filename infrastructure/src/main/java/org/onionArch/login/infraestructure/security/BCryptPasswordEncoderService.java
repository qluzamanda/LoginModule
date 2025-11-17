package org.onionArch.login.infraestructure.security;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.application.service.PasswordEncoder;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@Profile("BCrypt")
public class BCryptPasswordEncoderService implements PasswordEncoder {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public String encode(String rawPassword) {
        log.debug("Encoding password using BCrypt algorithm");
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean verify(String rawPassword, String encodedPassword) {
        log.debug("Verifying password using BCrypt algorithm");
        boolean matches = encoder.matches(rawPassword, encodedPassword);
        log.debug("Password verification result: {}", matches);
        return matches;
    }


}
