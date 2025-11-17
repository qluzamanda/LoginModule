package org.onionArch.login.domain.Exceptions;

public final class AuthenticationFailedException extends RuntimeException {
    public AuthenticationFailedException(String message) { super(message); }
}
