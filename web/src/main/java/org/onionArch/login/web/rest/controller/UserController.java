package org.onionArch.login.web.rest.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.onionArch.login.application.dto.AuthenticatedUserDto;
import org.onionArch.login.application.dto.UserLoginDto;
import org.onionArch.login.domain.model.Role;
import org.onionArch.login.domain.model.User;
import org.onionArch.login.application.service.UserInfraService;
import org.onionArch.login.infraestructure.service.AuthService;
import org.onionArch.login.web.rest.dto.RegisterRequest;
import org.onionArch.login.web.rest.dto.UserResponse;
import org.onionArch.login.web.utils.RoleUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Operaciones relacionadas con usuarios")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(
            summary = "Registrar un nuevo usuario",
            description = "Crea un usuario nuevo con username, password y un rol."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario creado"),
            @ApiResponse(responseCode = "409", description = "El username ya existe")
    })
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@RequestBody RegisterRequest request) {
        log.debug("Received registration request for username: {}", request.username());

        Set<Role> roles = RoleUtils.toRoleSet(request.roles());

        UserLoginDto userDto = new UserLoginDto(
                request.username(),
                request.password(),
                roles
        );

        authService.register(userDto);

        log.debug("User registered successfully via API: {}", request.username());
        return ResponseEntity.status(HttpStatus.CREATED).body(new UserResponse(
                request.username(),
                roles.stream().map(Enum::name).collect(Collectors.toSet())
        ));
    }

    @Operation(
            summary = "Obtener usuario por username",
            description = "Retorna la información del usuario."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @GetMapping("/load/{username}")
    public ResponseEntity<UserResponse> load(@PathVariable String username) {
        log.debug("Received request to load user with username: {}", username);
        User user = authService.load(username);
        log.debug("User loaded successfully via API: {}", username);
        return ResponseEntity.ok(new UserResponse(
                user.getUsername(),
                user.getRoles().stream().map(Enum::name).collect(Collectors.toSet()
                )));

    }

}