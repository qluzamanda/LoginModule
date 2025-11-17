package org.onionArch.login.domain.Exceptions;

public final class UserAlreadyExistsException extends RuntimeException {
    public UserAlreadyExistsException(String message) {
        super(message);
    }
}