package org.onionArch.login.infraestructure.config;

import org.onionArch.login.application.service.PasswordEncoder;
import org.onionArch.login.application.usecases.loadUser.LoadUser;
import org.onionArch.login.application.usecases.loadUser.LoadUserUserCase;
import org.onionArch.login.application.usecases.login.LoginUser;
import org.onionArch.login.application.usecases.login.LoginUserUseCase;
import org.onionArch.login.application.usecases.register.RegisterUser;
import org.onionArch.login.application.usecases.register.RegisterUserUseCase;
import org.onionArch.login.domain.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationConfig {

    @Bean
    public LoadUser loadUser(UserRepository userRepository) {
        return new LoadUserUserCase(userRepository);
    }

    @Bean
    public LoginUser loginUser(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return new LoginUserUseCase(userRepository, passwordEncoder);
    }

    @Bean
    public RegisterUser registerUser(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return new RegisterUserUseCase(userRepository, passwordEncoder);
    }
}
