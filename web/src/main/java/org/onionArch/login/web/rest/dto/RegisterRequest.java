package org.onionArch.login.web.rest.dto;

import org.onionArch.login.domain.model.Role;

import java.util.Set;

public record RegisterRequest(String username,
                              String password,
                              Set<String> roles) {}

