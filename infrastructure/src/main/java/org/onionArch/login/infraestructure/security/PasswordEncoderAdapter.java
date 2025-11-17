package org.onionArch.login.infraestructure.security;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.application.service.PasswordEncoder;

/**
 * Adapter that bridges the application layer PasswordEncoder to Spring Security's PasswordEncoder.
 * This allows the security configuration to use whichever encoder is active based on the Spring profile.
 */
@Slf4j
public class PasswordEncoderAdapter implements org.springframework.security.crypto.password.PasswordEncoder {

    private final PasswordEncoder applicationPasswordEncoder;

    public PasswordEncoderAdapter(PasswordEncoder applicationPasswordEncoder) {
        this.applicationPasswordEncoder = applicationPasswordEncoder;
    }

    @Override
    public String encode(CharSequence rawPassword) {
        log.debug("Delegating password encoding to application layer encoder");
        return applicationPasswordEncoder.encode(rawPassword.toString());
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        log.debug("Delegating password verification to application layer encoder");
        return applicationPasswordEncoder.verify(rawPassword.toString(), encodedPassword);
    }
}
