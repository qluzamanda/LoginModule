package org.onionArch.login.application.service;

import org.onionArch.login.domain.model.User;
import org.onionArch.login.domain.repository.UserRepository;

public interface UserInfraService {

    public User loadUser(String username) ;

    public User register(User user);

    public boolean existsByUsername(String username);

}
