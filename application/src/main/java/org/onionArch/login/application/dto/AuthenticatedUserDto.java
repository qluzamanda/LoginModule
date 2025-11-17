package org.onionArch.login.application.dto;

import org.onionArch.login.domain.model.Role;

import java.util.Set;
import java.util.UUID;

public class AuthenticatedUserDto {
    public final UUID userId;
    public final String username;
    public final Set<Role> roles;

    public AuthenticatedUserDto(UUID userId, String username, Set<Role> roles) {
        this.userId = userId;
        this.username = username;
        this.roles = roles;
    }
}
