package org.onionArch.login.application.usecases.register;

import org.onionArch.login.application.dto.UserLoginDto;

public interface RegisterUser {
    void register(UserLoginDto dto);
}
