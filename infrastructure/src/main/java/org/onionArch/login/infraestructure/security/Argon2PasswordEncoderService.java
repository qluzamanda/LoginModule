package org.onionArch.login.infraestructure.security;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.application.service.PasswordEncoder;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@Profile("Argon2")
public class Argon2PasswordEncoderService implements PasswordEncoder {
    private final Argon2PasswordEncoder encoder;

    public Argon2PasswordEncoderService() {
        this.encoder = new Argon2PasswordEncoder(
                16,   // saltLength (bytes)
                32,   // hashLength (bytes)
                1,    // parallelism (hilos)
                4096, // memory (KB) → 4 MB
                3     // iterations
        );
    }

    @Override
    public String encode(String rawPassword) {
        log.debug("Encoding password using Argon2 algorithm");
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean verify(String rawPassword, String encodedPassword) {
        log.debug("Verifying password using Argon2 algorithm");
        boolean matches = encoder.matches(rawPassword, encodedPassword);
        log.debug("Password verification result: {}", matches);
        return matches;
    }
}
