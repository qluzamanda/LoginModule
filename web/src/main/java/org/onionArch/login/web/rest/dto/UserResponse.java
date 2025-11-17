package org.onionArch.login.web.rest.dto;

import java.util.Set;

public record UserResponse(
                           String username,
                           Set<String> roles) {
}
