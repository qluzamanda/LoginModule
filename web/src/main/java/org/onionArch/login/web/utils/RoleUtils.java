package org.onionArch.login.web.utils;

import org.onionArch.login.domain.model.Role;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class RoleUtils {

    public static Set<Role> toRoleSet(Set<String> roles) {

        Set<Role> mapped = Optional.ofNullable(roles)
                .orElse(Set.of())
                .stream()
                .map(r -> {
                    try {
                        return Role.valueOf(r.toUpperCase());
                    } catch (IllegalArgumentException e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return mapped.isEmpty() ? Set.of(Role.USER) : mapped;
    }
}
