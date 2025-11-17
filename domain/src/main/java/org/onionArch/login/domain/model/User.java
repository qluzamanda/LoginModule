package org.onionArch.login.domain.model;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
@Getter
public final class User {
    private final UUID id;
    private final String username;
    private final String passwordHash;
    private final Set<Role> roles;

    public User(UUID id, String username, String passwordHash, Set<Role> roles) {
        this.id = Objects.requireNonNull(id);
        this.username = Objects.requireNonNull(username);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.roles = Set.copyOf(Objects.requireNonNull(roles));
    }


    public Set<Role> roles() { return roles; }

    public User withPasswordHash(String newHash) {
        return new User(this.id, this.username, newHash, this.roles);
    }

    public User withRoles(Set<Role> newRoles) {
        return new User(this.id, this.username, this.passwordHash, newRoles);
    }
}
