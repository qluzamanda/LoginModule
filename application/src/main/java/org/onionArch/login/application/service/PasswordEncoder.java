package org.onionArch.login.application.service;

public interface PasswordEncoder {
    String encode(String rawPassword);
    boolean verify(String rawPassword, String hashed);
}
