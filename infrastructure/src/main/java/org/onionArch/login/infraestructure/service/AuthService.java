package org.onionArch.login.infraestructure.service;

import org.onionArch.login.application.usecases.loadUser.LoadUser;
import org.onionArch.login.application.usecases.login.LoginUser;
import org.onionArch.login.application.usecases.register.RegisterUser;

public interface AuthService extends LoadUser, RegisterUser, LoginUser {
}
