package org.onionArch.login.application.usecases.login;

import org.onionArch.login.application.dto.AuthenticatedUserDto;
import org.onionArch.login.application.dto.UserLoginDto;

public interface LoginUser {
    public AuthenticatedUserDto authenticate(UserLoginDto dto);
}
