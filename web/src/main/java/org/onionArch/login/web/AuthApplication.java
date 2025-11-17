package org.onionArch.login.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "org.onionArch.login")
@EnableJpaRepositories(basePackages = "org.onionArch.login.infraestructure.repository")
@EntityScan(basePackages = "org.onionArch.login.infraestructure.entity")
public class AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
