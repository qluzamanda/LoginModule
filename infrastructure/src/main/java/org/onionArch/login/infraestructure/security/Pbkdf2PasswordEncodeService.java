package org.onionArch.login.infraestructure.security;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.application.service.PasswordEncoder;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@Profile("PBKDF2")
public class Pbkdf2PasswordEncodeService implements PasswordEncoder {
    private final Pbkdf2PasswordEncoder encoder;

    public Pbkdf2PasswordEncodeService() {
        this.encoder = new Pbkdf2PasswordEncoder(
                "",      // secret
                16,      // saltLength (bytes)
                310000,  // iterations
                256      // hashWidth (bits)
        );
    }
    @Override
    public String encode(String rawPassword) {
        log.debug("Encoding password using PBKDF2 algorithm");
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean verify(String rawPassword, String encodedPassword) {
        log.debug("Verifying password using PBKDF2 algorithm");
        boolean matches = encoder.matches(rawPassword, encodedPassword);
        log.debug("Password verification result: {}", matches);
        return matches;
    }
}
