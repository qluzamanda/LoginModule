package org.onionArch.login.web.exception;

import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.domain.Exceptions.AuthenticationFailedException;
import org.onionArch.login.domain.Exceptions.MissingFieldException;
import org.onionArch.login.domain.Exceptions.UserAlreadyExistsException;
import org.onionArch.login.domain.Exceptions.UserNotFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@Slf4j
@RestControllerAdvice
public class RestExceptionHandler {
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<Error> handleUserAlreadyExistsException(UserAlreadyExistsException ex) {
        log.warn("User already exists exception: {}", ex.getMessage());
        Error error = new Error("UserAlreadyExists", ex.getMessage());
        return ResponseEntity.status(409).body(error);
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<Error> handleAuthenticationFailedException(AuthenticationFailedException ex) {
        log.warn("Authentication failed exception: {}", ex.getMessage());
        Error error = new Error("AuthenticationFailed", ex.getMessage());
        return ResponseEntity.status(401).body(error);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Error> handleUserNotFoundException(UserNotFoundException ex) {
        log.warn("User not found exception: {}", ex.getMessage());
        Error error = new Error("UserNotFound", ex.getMessage());
        return ResponseEntity.status(404).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Error> handleGenericException(Exception ex) {
        log.error("Unexpected error occurred", ex);
        Error error = new Error("InternalServerError", "An unexpected error occurred.");
        return ResponseEntity.status(500).body(error);
    }

    @ExceptionHandler(MissingFieldException.class)
    public ResponseEntity<?> handleMissingFieldException(MissingFieldException ex) {
        return ResponseEntity
                .badRequest()
                .body(Map.of(
                        "error", ex.getMessage(),
                        "status", 400
                ));
    }
}
