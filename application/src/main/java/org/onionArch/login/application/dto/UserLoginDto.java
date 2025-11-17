package org.onionArch.login.application.dto;

import org.onionArch.login.domain.model.Role;

import java.util.Set;

public class UserLoginDto {
    public final String username;
    public final String password;
    public final Set<Role> roles;

    public UserLoginDto(String username, String password, Set<Role> roles) {
        this.username = username;
        this.password = password;
        this.roles = roles;
    }
}
