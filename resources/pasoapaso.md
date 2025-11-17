# GUÍA PASO A PASO - RESOLUCIÓN DE DEBILIDADES CRÍTICAS
# Login Service - Arquitectura Cebolla

**Fecha:** 2025-11-14
**Proyecto:** login-service v1.0.0

---

## ÍNDICE

1. [Issue Crítico #1: PasswordEncoder NO IMPLEMENTADO](#issue-crítico-1-passwordencoder-no-implementado)
2. [Issue Crítico #2: Contraseñas en TEXTO PLANO](#issue-crítico-2-contraseñas-en-texto-plano)
3. [Issue Crítico #3: Spring Security SIN CONFIGURAR](#issue-crítico-3-spring-security-sin-configurar)
4. [Issue Crítico #4: Credenciales HARDCODEADAS](#issue-crítico-4-credenciales-hardcodeadas)
5. [Issue Crítico #5: UserRepository DUPLICADO](#issue-crítico-5-userrepository-duplicado)
6. [Issue Crítico #6: ddl-auto=update en Producción](#issue-crítico-6-ddl-autoupdate-en-producción)
7. [Issue Crítico #7: Component Scanning Incorrecto](#issue-crítico-7-component-scanning-incorrecto)
8. [Issue Crítico #8: Sin TESTS](#issue-crítico-8-sin-tests)
9. [Issue Crítico #9: Sin Manejo Global de Excepciones](#issue-crítico-9-sin-manejo-global-de-excepciones)

---

## 🔴 ISSUE CRÍTICO #1: PasswordEncoder NO IMPLEMENTADO

### ¿Qué está mal?
Tienes una interfaz `PasswordEncoder` en `application/service/PasswordEncoder.java` pero **no existe ninguna clase que la implemente**. Sin implementación, no puedes hashear contraseñas.

### Paso a paso para resolver:

#### PASO 1: Crear la implementación en el módulo `infrastructure`

**Archivo a crear:** `infrastructure/src/main/java/org/onionArch/login/infraestructure/security/BCryptPasswordEncoderAdapter.java`

```java
package org.onionArch.login.infraestructure.security;

import org.onionArch.login.application.service.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component  // Importante: esto hace que Spring lo detecte
public class BCryptPasswordEncoderAdapter implements PasswordEncoder {

    // Spring Security ya tiene BCryptPasswordEncoder
    private final org.springframework.security.crypto.password.PasswordEncoder encoder;

    public BCryptPasswordEncoderAdapter() {
        // Cost factor 12 = más seguro pero más lento (recomendado para producción)
        this.encoder = new BCryptPasswordEncoder(12);
    }

    @Override
    public String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException("Password cannot be null or blank");
        }
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean verify(String rawPassword, String hashed) {
        if (rawPassword == null || hashed == null) {
            return false;
        }
        return encoder.matches(rawPassword, hashed);
    }
}
```

#### PASO 2: Verificar que la dependencia de Spring Security está en el POM

Ya la tienes en `infrastructure/pom.xml:33`, así que este paso está OK ✅

#### PASO 3: Verificar que se detecte el bean

Como usaste `@Component`, Spring lo detectará automáticamente (una vez que arreglemos el component scanning en el Issue #7).

#### Tiempo estimado: 2 horas

---

## 🔴 ISSUE CRÍTICO #2: Contraseñas en TEXTO PLANO

### ¿Qué está mal?
En `web/controller/UserController.java:54`, estás pasando la contraseña **sin hashear** directamente al constructor de User:

```java
User user = new User(
    UUID.randomUUID(),
    request.username(),
    request.password(),  // ⚠️ TEXTO PLANO - PELIGRO
    roles
);
```

### Paso a paso para resolver:

#### PASO 1: El problema real

El **controlador no debería crear el User**. Esa lógica pertenece a la capa de aplicación.

#### PASO 2: Refactorizar el controlador para usar el caso de uso `RegisterUser`

**Antes (INCORRECTO):**
```java
@PostMapping
public ResponseEntity<UserResponse> register(@RequestBody RegisterRequest request) {
    if (userService.existsByUsername(request.username())) {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
    Set<Role> roles = request.roles().stream()
            .map(String::toUpperCase)
            .map(Role::valueOf)
            .collect(Collectors.toSet());

    User user = new User(
        UUID.randomUUID(),
        request.username(),
        request.password(),  // ⚠️ PROBLEMA
        roles
    );

    User saved = userService.register(user);
    // ...
}
```

**Después (CORRECTO):**

Modificar `web/controller/UserController.java`:

```java
package org.onionArch.login.web.rest.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.onionArch.login.application.dto.UserLoginDto;
import org.onionArch.login.application.usecases.register.RegisterUserUseCase;
import org.onionArch.login.application.usecases.login.LoginUserUseCase;
import org.onionArch.login.domain.model.Role;
import org.onionArch.login.web.rest.dto.RegisterRequest;
import org.onionArch.login.web.rest.dto.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Operaciones relacionadas con usuarios")
public class UserController {

    // Cambiar de UserInfraService a los casos de uso
    private final RegisterUser registerUserUseCase;
    private final ValidationUser validationUserUseCase;

    public UserController(RegisterUser registerUserUseCase,
                         ValidationUser validationUserUseCase) {
        this.registerUserUseCase = registerUserUseCase;
        this.validationUserUseCase = validationUserUseCase;
    }

    @Operation(
            summary = "Registrar un nuevo usuario",
            description = "Crea un usuario nuevo con username, password y un rol."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario creado"),
            @ApiResponse(responseCode = "409", description = "El username ya existe")
    })
    @PostMapping
    public ResponseEntity<UserResponse> register(@RequestBody RegisterRequest request) {
        // Convertir el request DTO a application DTO
        Set<Role> roles = request.roles().stream()
                .map(String::toUpperCase)
                .map(Role::valueOf)
                .collect(Collectors.toSet());

        UserLoginDto loginDto = new UserLoginDto(
            request.username(),
            request.password(),
            roles
        );

        // El caso de uso se encarga de hashear y guardar
        registerUserUseCase.register(loginDto);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UserResponse(request.username(), request.roles()));
    }

    @Operation(
            summary = "Obtener usuario por username",
            description = "Retorna la información del usuario."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @GetMapping("/{username}")
    public ResponseEntity<UserResponse> load(@PathVariable String username) {
        // Este método necesitará refactorización después
        // Por ahora, puedes usar ValidationUser para autenticar
        throw new UnsupportedOperationException("Implementar con ValidationUser");
    }
}
```

#### PASO 3: Verificar que el DTO `UserLoginDto` tiene un campo para roles

Revisar/modificar `application/dto/UserLoginDto.java`:

```java
package org.onionArch.login.application.dto;

import org.onionArch.login.domain.model.Role;
import java.util.Set;

public class UserLoginDto {
    public final String username;
    public final String password;
    public final Set<Role> roles;  // Asegúrate de que este campo existe

    public UserLoginDto(String username, String password, Set<Role> roles) {
        this.username = username;
        this.password = password;
        this.roles = roles;
    }
}
```

#### PASO 4: Verificar que `RegisterUser` use el PasswordEncoder correctamente

Tu archivo `application/usecases/RegisterUser.java` **YA lo hace correctamente** en la línea 29:
```java
String hash = encoder.hash(dto.password);  // ✅ Correcto
```

El problema es solo en el controlador.

#### Tiempo estimado: 1 hora

---

## 🔴 ISSUE CRÍTICO #3: Spring Security SIN CONFIGURAR

### ¿Qué está mal?
`SecurityConfig.java` está completamente **vacío**. Spring Security está en las dependencias pero no hace nada.

### Paso a paso para resolver:

#### PASO 1: Reemplazar el contenido de `infrastructure/config/SecurityConfig.java`

```java
package org.onionArch.login.infraestructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.onionArch.login.domain.repository.UserRepository;
import org.onionArch.login.domain.model.User;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final UserRepository userRepository;

    public SecurityConfig(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Deshabilitar CSRF para APIs REST (si fuera web app, habilitarlo)
            .csrf(AbstractHttpConfigurer::disable)

            // Configurar autorización
            .authorizeHttpRequests(auth -> auth
                // Permitir registro sin autenticación
                .requestMatchers(HttpMethod.POST, "/api/users").permitAll()

                // Permitir Swagger/OpenAPI sin autenticación (solo en dev)
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()

                // Permitir health checks
                .requestMatchers("/actuator/health").permitAll()

                // Todo lo demás requiere autenticación
                .anyRequest().authenticated()
            )

            // Configurar Basic Authentication
            .httpBasic(Customizer.withDefaults())

            // Stateless sessions (para APIs REST)
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            );

        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                    "User not found: " + username));

            // Convertir User del dominio a UserDetails de Spring Security
            return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())  // BCrypt hash
                .roles(user.getRoles().stream()
                    .map(Enum::name)
                    .toArray(String[]::new))
                .build();
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // Este bean lo usa Spring Security internamente
        return new BCryptPasswordEncoder(12);
    }
}
```

#### PASO 2: Entender qué hace cada parte:

- **`@Configuration` + `@EnableWebSecurity`**: Activa Spring Security
- **`csrf().disable()`**: APIs REST no necesitan CSRF (usa tokens en su lugar)
- **`POST /api/users permitAll()`**: Permite registro sin autenticación
- **`anyRequest().authenticated()`**: Todo lo demás requiere login
- **`httpBasic()`**: Activa Basic Authentication (username:password en header)
- **`STATELESS`**: No guarda sesión en servidor (para APIs)
- **`UserDetailsService`**: Le dice a Spring cómo cargar usuarios desde tu BD

#### PASO 3: Probar la autenticación

Una vez implementado, podrás hacer:

```bash
# Registro (sin autenticación)
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"Pass1234!","roles":["USER"]}'

# Obtener usuario (CON autenticación Basic)
curl -X GET http://localhost:8080/api/users/john \
  -u john:Pass1234!

# Sin autenticación = 401 Unauthorized
curl -X GET http://localhost:8080/api/users/john
```

#### Tiempo estimado: 4 horas

---

## 🔴 ISSUE CRÍTICO #4: Credenciales HARDCODEADAS

### ¿Qué está mal?
En `application.properties` tienes:
```properties
spring.datasource.username=authuser
spring.datasource.password=authpass
```

Esto es **peligroso** porque:
- Las credenciales están en el código fuente
- Se suben a Git (riesgo de exposición)
- No puedes cambiarlas sin recompilar

### Paso a paso para resolver:

#### PASO 1: Modificar `web/src/main/resources/application.properties`

```properties
# Base de datos - Usar variables de entorno
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/auth}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}

# JPA/Hibernate
spring.jpa.hibernate.ddl-auto=${DDL_AUTO:validate}
spring.jpa.show-sql=${SHOW_SQL:false}
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.properties.hibernate.format_sql=false

# Server
server.port=${SERVER_PORT:8080}

# Perfiles
spring.profiles.active=${SPRING_PROFILE:dev}
```

**Explicación:**
- `${DB_USERNAME}`: Lee la variable de entorno `DB_USERNAME`
- `${DB_URL:jdbc:postgresql://localhost:5432/auth}`: Lee `DB_URL`, si no existe usa el valor por defecto después de `:`

#### PASO 2: Crear archivo `.env` (para desarrollo local)

Crear en la raíz del proyecto: `.env`

```bash
# Base de datos
DB_URL=jdbc:postgresql://localhost:5432/auth
DB_USERNAME=authuser
DB_PASSWORD=authpass

# Configuración
DDL_AUTO=update
SHOW_SQL=true
SERVER_PORT=8080
SPRING_PROFILE=dev
```

#### PASO 3: Agregar `.env` al `.gitignore`

Crear/modificar `.gitignore` en la raíz:

```gitignore
# Variables de entorno
.env
.env.local
.env.*.local

# IDEs
.idea/
*.iml
.vscode/
.classpath
.project
.settings/

# Build
target/
*.class
*.jar
*.war

# Logs
logs/
*.log

# OS
.DS_Store
Thumbs.db
```

#### PASO 4: Crear archivo `.env.example` (para documentación)

Crear `.env.example`:

```bash
# Copia este archivo a .env y configura tus valores

# Base de datos PostgreSQL
DB_URL=jdbc:postgresql://localhost:5432/auth
DB_USERNAME=tu_usuario_aqui
DB_PASSWORD=tu_password_aqui

# Configuración de desarrollo
DDL_AUTO=update
SHOW_SQL=true
SERVER_PORT=8080
SPRING_PROFILE=dev
```

#### PASO 5: Cargar variables en desarrollo (IntelliJ IDEA)

1. Run → Edit Configurations
2. Selecciona tu aplicación (AuthApplication)
3. Environment variables → Click en "..."
4. Agregar manualmente o usar plugin "EnvFile"
5. Alternativamente, instalar plugin "EnvFile" y cargar el archivo `.env`

#### PASO 6: En producción/staging

**Opción A - Docker:**
```yaml
# docker-compose.yml
version: '3.8'

services:
  postgres:
    image: postgres:15
    environment:
      POSTGRES_DB: auth
      POSTGRES_USER: authuser
      POSTGRES_PASSWORD: authpass
    ports:
      - "5432:5432"

  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      - DB_URL=jdbc:postgresql://postgres:5432/auth
      - DB_USERNAME=${DB_USERNAME}
      - DB_PASSWORD=${DB_PASSWORD}
      - DDL_AUTO=validate
      - SHOW_SQL=false
      - SPRING_PROFILE=prod
    depends_on:
      - postgres
```

**Opción B - Kubernetes:**
```yaml
# secret.yaml
apiVersion: v1
kind: Secret
metadata:
  name: db-credentials
type: Opaque
data:
  username: YXV0aHVzZXI=  # base64 encoded
  password: YXV0aHBhc3M=

---
# deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: login-service
spec:
  template:
    spec:
      containers:
      - name: app
        image: login-service:1.0.0
        env:
        - name: DB_USERNAME
          valueFrom:
            secretKeyRef:
              name: db-credentials
              key: username
        - name: DB_PASSWORD
          valueFrom:
            secretKeyRef:
              name: db-credentials
              key: password
```

**Opción C - AWS/Cloud:**
Usar AWS Secrets Manager, Azure Key Vault, Google Secret Manager, etc.

#### Tiempo estimado: 1 hora

---

## 🔴 ISSUE CRÍTICO #5: UserRepository DUPLICADO

### ¿Qué está mal?
Tienes **DOS interfaces con el mismo nombre** en lugares diferentes:

1. `domain/repository/UserRepository.java` - tiene 2 métodos
2. `application/repository/UserRepository.java` - tiene 3 métodos (incluye `findByEmail`)

Esto viola la arquitectura cebolla: **el repositorio debe estar SOLO en domain**.

### Paso a paso para resolver:

#### PASO 1: Decidir qué métodos necesitas

¿Necesitas `findByEmail`?
- Si **SÍ**: Agrégalo al repositorio del domain (ver PASO 5 opcional)
- Si **NO**: Solo elimina el de application

Voy a asumir que **NO lo necesitas** (no se usa en ningún lado).

#### PASO 2: ELIMINAR el archivo `application/repository/UserRepository.java`

```bash
# Desde la terminal
rm application/src/main/java/org/onionArch/login/application/repository/UserRepository.java
```

O desde tu IDE: Click derecho → Delete

#### PASO 3: Actualizar imports en `RegisterUser.java`

Modificar `application/usecases/RegisterUser.java`:

```java
package org.onionArch.login.application.usecases;

import org.onionArch.login.application.dto.UserLoginDto;
// CAMBIAR ESTE IMPORT:
// ANTES: import org.onionArch.login.application.repository.UserRepository;
// DESPUÉS:
import org.onionArch.login.domain.repository.UserRepository;  // ✅ Domain
import org.onionArch.login.application.service.PasswordEncoder;
import org.onionArch.login.domain.Exceptions.UserAlreadyExistsException;
import org.onionArch.login.domain.model.User;

import java.util.UUID;

public class RegisterUser {
    private final UserRepository userRepo;  // Ahora usa el del domain
    private final PasswordEncoder encoder;

    public RegisterUser(UserRepository userRepo, PasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.encoder = encoder;
    }

    public void register(UserLoginDto dto) {
        if (dto.username == null || dto.username.isBlank())
            throw new IllegalArgumentException("username required");
        if (dto.password == null || dto.password.isBlank())
            throw new IllegalArgumentException("password required");

        if (userRepo.findByUsername(dto.username).isPresent())
            throw new UserAlreadyExistsException("User already exist: " + dto.username);

        String hash = encoder.hash(dto.password);

        User user = new User(UUID.randomUUID(), dto.username, hash, dto.roles);

        userRepo.save(user);
    }
}
```

#### PASO 4: Actualizar imports en `ValidationUser.java`

Modificar `application/usecases/ValidationUser.java`:

```java
package org.onionArch.login.application.usecases;

import org.onionArch.login.application.dto.AuthenticatedUserDto;
import org.onionArch.login.application.dto.UserLoginDto;
// CAMBIAR:
import org.onionArch.login.domain.repository.UserRepository;  // ✅ Domain
import org.onionArch.login.application.service.PasswordEncoder;
import org.onionArch.login.domain.Exceptions.AuthenticationFailedException;

public class ValidationUser {
    private final UserRepository userRepo;
    private final PasswordEncoder encoder;

    public ValidationUser(UserRepository userRepo, PasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.encoder = encoder;
    }

    public AuthenticatedUserDto authenticate(UserLoginDto dto) {
        if (dto.username == null || dto.username.isBlank())
            throw new IllegalArgumentException("username required");
        if (dto.password == null || dto.password.isBlank())
            throw new IllegalArgumentException("password required");

        var userOpt = userRepo.findByUsername(dto.username);
        var user = userOpt.orElseThrow(() ->
                new AuthenticationFailedException("Invalid Credentials"));

        boolean ok = encoder.verify(dto.password, user.getPasswordHash());
        if (!ok)
            throw new AuthenticationFailedException("Invalid Credentials");

        return new AuthenticatedUserDto(user.getId(), user.getUsername(), user.getRoles());
    }
}
```

#### PASO 5: Verificar que compile

```bash
mvn clean compile
```

#### PASO 6: (Opcional) Si SÍ necesitas `findByEmail`

Si decides que sí lo necesitas, entonces:

1. **NO elimines** `application/repository/UserRepository.java`
2. Agregar `findByEmail` al repositorio del **domain**:

```java
// domain/repository/UserRepository.java
package org.onionArch.login.domain.repository;

import org.onionArch.login.domain.model.User;
import java.util.Optional;

public interface UserRepository {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);  // Agregar este
    User save(User user);
}
```

3. Implementarlo en `JpaUserRepositoryAdapter`:

```java
// infrastructure/adapter/JpaUserRepositoryAdapter.java
package org.onionArch.login.infraestructure.adapter;

import org.onionArch.login.domain.model.User;
import org.onionArch.login.domain.repository.UserRepository;
import org.onionArch.login.infraestructure.entity.UserEntity;
import org.onionArch.login.infraestructure.mapper.UserMapper;
import org.onionArch.login.infraestructure.repository.JpaUserRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaUserRepositoryAdapter implements UserRepository {
    private final JpaUserRepository jpa;

    public JpaUserRepositoryAdapter(JpaUserRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jpa.findByUsername(username)
                .map(UserMapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpa.findByEmail(email)
                .map(UserMapper::toDomain);
    }

    @Override
    public User save(User user) {
        UserEntity entity = UserMapper.toEntity(user);
        return UserMapper.toDomain(jpa.save(entity));
    }
}
```

4. Agregar el método en `JpaUserRepository`:

```java
// infrastructure/repository/JpaUserRepository.java
package org.onionArch.login.infraestructure.repository;

import org.onionArch.login.infraestructure.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface JpaUserRepository extends JpaRepository<UserEntity, UUID> {
    Optional<UserEntity> findByUsername(String username);
    Optional<UserEntity> findByEmail(String email);  // Agregar
}
```

5. Agregar campo email en `UserEntity`:

```java
// infrastructure/entity/UserEntity.java
package org.onionArch.login.infraestructure.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.onionArch.login.domain.model.Role;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users")
public class UserEntity {
    @Id
    @Column(columnDefinition = "BINARY(16)")
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(unique = true, length = 100)
    private String email;  // Agregar este campo

    @Column(nullable = false)
    private String password;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Set<Role> roles = new HashSet<>();

    public UserEntity(UUID id, String username, String password, Set<Role> roles) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.roles = roles;
    }
}
```

6. Actualizar el modelo de dominio `User` para incluir email (si es necesario).

#### Tiempo estimado: 2 horas

---

## 🔴 ISSUE CRÍTICO #6: ddl-auto=update en Producción

### ¿Qué está mal?
En `application.properties`:
```properties
spring.jpa.hibernate.ddl-auto=update
```

Esto hace que Hibernate **modifique automáticamente** el esquema de BD. En producción puede:
- Borrar columnas
- Perder datos
- Crear conflictos de migración

### Paso a paso para resolver:

#### PASO 1: Ya lo resolvimos en el Issue #4

Cuando externalizamos las credenciales, cambiamos a:

```properties
spring.jpa.hibernate.ddl-auto=${DDL_AUTO:validate}
```

#### PASO 2: Configurar perfiles (dev vs prod)

Crear `web/src/main/resources/application-dev.properties`:

```properties
# application-dev.properties - Perfil de DESARROLLO

# Base de datos
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# Logging
logging.level.org.onionArch=DEBUG
logging.level.org.springframework.security=DEBUG
logging.level.org.hibernate.SQL=DEBUG
logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE

# Swagger
springdoc.swagger-ui.enabled=true
```

Crear `web/src/main/resources/application-prod.properties`:

```properties
# application-prod.properties - Perfil de PRODUCCIÓN

# Base de datos
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.format_sql=false

# Logging
logging.level.org.onionArch=INFO
logging.level.org.springframework=WARN
logging.level.org.hibernate=WARN

# Seguridad
logging.level.org.springframework.security=INFO

# Swagger - Deshabilitar en producción
springdoc.swagger-ui.enabled=false
springdoc.api-docs.enabled=false

# Actuator - Solo health
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never
```

Crear `web/src/main/resources/application-staging.properties`:

```properties
# application-staging.properties - Perfil de STAGING

# Base de datos
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.format_sql=false

# Logging
logging.level.org.onionArch=DEBUG
logging.level.org.springframework=INFO
logging.level.org.hibernate=INFO

# Swagger - Habilitado para testing
springdoc.swagger-ui.enabled=true

# Actuator - Más endpoints para debugging
management.endpoints.web.exposure.include=health,info,metrics
management.endpoint.health.show-details=when-authorized
```

#### PASO 3: Activar perfil según entorno

**En desarrollo local (.env):**
```bash
SPRING_PROFILE=dev
```

**En staging:**
```bash
SPRING_PROFILES_ACTIVE=staging
```

**En producción:**
```bash
SPRING_PROFILES_ACTIVE=prod
```

#### PASO 4: (Recomendado) Implementar Flyway para migraciones

Agregar en `web/pom.xml`:

```xml
<dependencies>
    <!-- Existentes... -->

    <!-- Flyway para migraciones de BD -->
    <dependency>
        <groupId>org.flywaydb</groupId>
        <artifactId>flyway-core</artifactId>
    </dependency>
    <dependency>
        <groupId>org.flywaydb</groupId>
        <artifactId>flyway-database-postgresql</artifactId>
    </dependency>
</dependencies>
```

#### PASO 5: Crear script de migración inicial

Crear directorio: `web/src/main/resources/db/migration/`

Crear `web/src/main/resources/db/migration/V1__initial_schema.sql`:

```sql
-- V1__initial_schema.sql
-- Migración inicial del esquema de base de datos

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Índice para búsquedas rápidas por username
CREATE INDEX idx_users_username ON users(username);

-- Tabla de roles de usuarios
CREATE TABLE IF NOT EXISTS user_roles (
    user_id UUID NOT NULL,
    role VARCHAR(20) NOT NULL,
    PRIMARY KEY (user_id, role),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Comentarios para documentación
COMMENT ON TABLE users IS 'Tabla principal de usuarios del sistema';
COMMENT ON COLUMN users.password IS 'Password hasheado con BCrypt';
COMMENT ON TABLE user_roles IS 'Relación muchos-a-muchos entre usuarios y roles';
```

#### PASO 6: Configurar Flyway en application.properties

En `web/src/main/resources/application.properties`:

```properties
# Flyway - Migraciones de base de datos
spring.flyway.enabled=true
spring.flyway.baseline-on-migrate=true
spring.flyway.locations=classpath:db/migration
spring.flyway.baseline-version=0
spring.flyway.baseline-description=Initial baseline
```

#### PASO 7: Crear migraciones adicionales

Cuando necesites cambiar el esquema, crea un nuevo archivo:

`V2__add_email_field.sql`:
```sql
-- V2__add_email_field.sql
ALTER TABLE users ADD COLUMN email VARCHAR(100) UNIQUE;
CREATE INDEX idx_users_email ON users(email);
```

`V3__add_audit_fields.sql`:
```sql
-- V3__add_audit_fields.sql
ALTER TABLE users ADD COLUMN created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE users ADD COLUMN updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE users ADD COLUMN last_login TIMESTAMP;
```

#### PASO 8: Verificar migraciones

```bash
# Al iniciar la aplicación, Flyway ejecutará las migraciones automáticamente
# Verificar en los logs:
# Flyway Community Edition X.X.X
# Successfully validated 3 migrations
# Current version of schema "public": 3
```

#### Tiempo estimado: 1 hora (+ 3 horas si implementas Flyway)

---

## 🔴 ISSUE CRÍTICO #7: Component Scanning Incorrecto

### ¿Qué está mal?
Tu clase principal está en:
```
web/src/main/java/org/onionArch/login/web/AuthApplication.java
```

Con `@SpringBootApplication`, Spring solo escanea:
- `org.onionArch.login.web` y sus subpaquetes

Pero tus beans están en:
- `org.onionArch.login.infraestructure.*`
- `org.onionArch.login.application.*`

**Resultado:** Spring NO detecta tus servicios, repositorios, configuraciones.

### Paso a paso para resolver:

#### OPCIÓN 1 (Recomendada): Mover AuthApplication al paquete raíz

##### PASO 1: Crear el nuevo directorio

Crear: `web/src/main/java/org/onionArch/login/`

##### PASO 2: Mover la clase

Mover `AuthApplication.java` desde:
```
web/src/main/java/org/onionArch/login/web/AuthApplication.java
```

Hacia:
```
web/src/main/java/org/onionArch/login/AuthApplication.java
```

##### PASO 3: Actualizar el package

```java
package org.onionArch.login;  // Sin .web

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication  // Ahora escanea org.onionArch.login.* y todos los subpaquetes
public class AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
```

---

#### OPCIÓN 2: Especificar scanBasePackages (si no quieres mover)

Si prefieres mantener la clase en `web`:

```java
package org.onionArch.login.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "org.onionArch.login")  // Escanea todo el paquete
public class AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
```

---

#### PASO 4: Verificar que funciona

Agregar logging temporal para verificar que los beans se detectan:

```java
package org.onionArch.login;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }

    // Verificar beans detectados (TEMPORAL - eliminar después)
    @Bean
    public CommandLineRunner checkBeans(ApplicationContext ctx) {
        return args -> {
            System.out.println("\n=== BEANS DETECTADOS ===");
            String[] beans = ctx.getBeanDefinitionNames();
            int count = 0;
            for (String bean : beans) {
                if (bean.contains("onionArch") || bean.contains("User") ||
                    bean.contains("Security") || bean.contains("Password")) {
                    System.out.println("✓ " + bean);
                    count++;
                }
            }
            System.out.println("Total beans del proyecto: " + count);
            System.out.println("========================\n");
        };
    }
}
```

Al iniciar, deberías ver en los logs:

```
=== BEANS DETECTADOS ===
✓ authApplication
✓ jpaUserRepositoryAdapter
✓ jpaUserRepository
✓ registerUser
✓ validationUser
✓ bCryptPasswordEncoderAdapter
✓ securityConfig
✓ userController
✓ userInfraServiceImp
Total beans del proyecto: 9
========================
```

Si no ves estos beans, el component scanning está mal configurado.

#### PASO 5: Eliminar el código de verificación

Una vez verificado que funciona, **eliminar** el método `checkBeans()` del código.

#### Tiempo estimado: 0.5 horas

---

## 🔴 ISSUE CRÍTICO #8: Sin TESTS

### ¿Qué está mal?
No existe **ningún test** en el proyecto. Esto significa:
- No sabes si el código funciona
- Los cambios pueden romper cosas sin que lo sepas
- No puedes refactorizar con confianza

### Paso a paso para crear tests:

#### PASO 1: Crear estructura de directorios

```bash
# Domain tests
mkdir -p domain/src/test/java/org/onionArch/login/domain/model

# Application tests
mkdir -p application/src/test/java/org/onionArch/login/application/usecases

# Infrastructure tests
mkdir -p infrastructure/src/test/java/org/onionArch/login/infraestructure/adapter

# Web tests
mkdir -p web/src/test/java/org/onionArch/login/web/rest/controller
mkdir -p web/src/test/resources
```

#### PASO 2: Agregar dependencias de testing

En `pom.xml` principal, verificar que existan:

```xml
<dependencies>
    <!-- Spring Boot Test -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>

    <!-- Spring Security Test -->
    <dependency>
        <groupId>org.springframework.security</groupId>
        <artifactId>spring-security-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

#### PASO 3: Test del modelo (Domain)

Crear `domain/src/test/java/org/onionArch/login/domain/model/UserTest.java`:

```java
package org.onionArch.login.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("User Domain Model Tests")
class UserTest {

    @Test
    @DisplayName("Debe crear un usuario con todos los campos")
    void shouldCreateUserWithAllFields() {
        // Given
        UUID id = UUID.randomUUID();
        String username = "testuser";
        String passwordHash = "$2a$12$hash";
        Set<Role> roles = Set.of(Role.USER);

        // When
        User user = new User(id, username, passwordHash, roles);

        // Then
        assertEquals(id, user.getId());
        assertEquals(username, user.getUsername());
        assertEquals(passwordHash, user.getPasswordHash());
        assertEquals(roles, user.getRoles());
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando username es null")
    void shouldThrowExceptionWhenUsernameIsNull() {
        // When & Then
        assertThrows(NullPointerException.class, () ->
            new User(UUID.randomUUID(), null, "hash", Set.of(Role.USER))
        );
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando password hash es null")
    void shouldThrowExceptionWhenPasswordHashIsNull() {
        assertThrows(NullPointerException.class, () ->
            new User(UUID.randomUUID(), "test", null, Set.of(Role.USER))
        );
    }

    @Test
    @DisplayName("Debe ser inmutable - withPasswordHash crea nueva instancia")
    void shouldBeImmutable() {
        // Given
        User user = new User(UUID.randomUUID(), "test", "hash", Set.of(Role.USER));

        // When
        User modified = user.withPasswordHash("newHash");

        // Then
        assertNotEquals(user.getPasswordHash(), modified.getPasswordHash());
        assertEquals("hash", user.getPasswordHash()); // Original no cambió
        assertEquals("newHash", modified.getPasswordHash());
    }

    @Test
    @DisplayName("La colección de roles debe ser inmutable")
    void rolesCollectionShouldBeImmutable() {
        // Given
        Set<Role> roles = new java.util.HashSet<>(Set.of(Role.USER));
        User user = new User(UUID.randomUUID(), "test", "hash", roles);

        // When
        roles.add(Role.ADMIN);  // Modificar el set original

        // Then
        assertEquals(1, user.getRoles().size());  // User no se afectó
        assertTrue(user.getRoles().contains(Role.USER));
        assertFalse(user.getRoles().contains(Role.ADMIN));
    }

    @Test
    @DisplayName("Debe crear nueva instancia con nuevos roles")
    void shouldCreateNewInstanceWithNewRoles() {
        // Given
        User user = new User(UUID.randomUUID(), "test", "hash", Set.of(Role.USER));

        // When
        User modified = user.withRoles(Set.of(Role.ADMIN, Role.MANAGER));

        // Then
        assertEquals(1, user.getRoles().size());
        assertEquals(2, modified.getRoles().size());
        assertTrue(modified.getRoles().contains(Role.ADMIN));
    }
}
```

#### PASO 4: Test de caso de uso (Application)

Crear `application/src/test/java/org/onionArch/login/application/usecases/RegisterUserTest.java`:

```java
package org.onionArch.login.application.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.onionArch.login.application.dto.UserLoginDto;
import org.onionArch.login.application.service.PasswordEncoder;
import org.onionArch.login.domain.Exceptions.UserAlreadyExistsException;
import org.onionArch.login.domain.model.Role;
import org.onionArch.login.domain.model.User;
import org.onionArch.login.domain.repository.UserRepository;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RegisterUser Use Case Tests")
class RegisterUserTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private RegisterUser registerUser;

    @BeforeEach
    void setUp() {
        registerUser = new RegisterUser(userRepository, passwordEncoder);
    }

    @Test
    @DisplayName("Debe registrar un nuevo usuario exitosamente")
    void shouldRegisterNewUserSuccessfully() {
        // Given
        UserLoginDto dto = new UserLoginDto("john", "Pass1234!", Set.of(Role.USER));
        when(userRepository.findByUsername("john")).thenReturn(Optional.empty());
        when(passwordEncoder.hash("Pass1234!")).thenReturn("$2a$12$hashedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        // When
        assertDoesNotThrow(() -> registerUser.register(dto));

        // Then
        verify(userRepository).findByUsername("john");
        verify(passwordEncoder).hash("Pass1234!");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("john", savedUser.getUsername());
        assertEquals("$2a$12$hashedPassword", savedUser.getPasswordHash());
        assertTrue(savedUser.getRoles().contains(Role.USER));
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el usuario ya existe")
    void shouldThrowExceptionWhenUserAlreadyExists() {
        // Given
        UserLoginDto dto = new UserLoginDto("existing", "Pass1234!", Set.of(Role.USER));
        User existingUser = new User(UUID.randomUUID(), "existing", "hash", Set.of(Role.USER));
        when(userRepository.findByUsername("existing")).thenReturn(Optional.of(existingUser));

        // When & Then
        UserAlreadyExistsException exception = assertThrows(
            UserAlreadyExistsException.class,
            () -> registerUser.register(dto)
        );

        assertTrue(exception.getMessage().contains("existing"));
        verify(userRepository).findByUsername("existing");
        verify(passwordEncoder, never()).hash(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando username es null")
    void shouldThrowExceptionWhenUsernameIsNull() {
        // Given
        UserLoginDto dto = new UserLoginDto(null, "Pass1234!", Set.of(Role.USER));

        // When & Then
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> registerUser.register(dto)
        );

        assertEquals("username required", exception.getMessage());
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando username está vacío")
    void shouldThrowExceptionWhenUsernameIsBlank() {
        // Given
        UserLoginDto dto = new UserLoginDto("  ", "Pass1234!", Set.of(Role.USER));

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> registerUser.register(dto));
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando password es null")
    void shouldThrowExceptionWhenPasswordIsNull() {
        // Given
        UserLoginDto dto = new UserLoginDto("john", null, Set.of(Role.USER));

        // When & Then
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> registerUser.register(dto)
        );

        assertEquals("password required", exception.getMessage());
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando password está vacío")
    void shouldThrowExceptionWhenPasswordIsBlank() {
        // Given
        UserLoginDto dto = new UserLoginDto("john", "  ", Set.of(Role.USER));

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> registerUser.register(dto));
    }

    @Test
    @DisplayName("Debe hashear la contraseña antes de guardar")
    void shouldHashPasswordBeforeSaving() {
        // Given
        String rawPassword = "MyPassword123!";
        String hashedPassword = "$2a$12$hashedVersion";
        UserLoginDto dto = new UserLoginDto("john", rawPassword, Set.of(Role.USER));

        when(userRepository.findByUsername("john")).thenReturn(Optional.empty());
        when(passwordEncoder.hash(rawPassword)).thenReturn(hashedPassword);
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        // When
        registerUser.register(dto);

        // Then
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals(hashedPassword, savedUser.getPasswordHash());
        assertNotEquals(rawPassword, savedUser.getPasswordHash());
    }
}
```

Crear también `ValidationUserTest.java`:

```java
package org.onionArch.login.application.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.onionArch.login.application.dto.AuthenticatedUserDto;
import org.onionArch.login.application.dto.UserLoginDto;
import org.onionArch.login.application.service.PasswordEncoder;
import org.onionArch.login.domain.Exceptions.AuthenticationFailedException;
import org.onionArch.login.domain.model.Role;
import org.onionArch.login.domain.model.User;
import org.onionArch.login.domain.repository.UserRepository;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ValidationUser Use Case Tests")
class ValidationUserTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private ValidationUser validationUser;

    @BeforeEach
    void setUp() {
        validationUser = new ValidationUser(userRepository, passwordEncoder);
    }

    @Test
    @DisplayName("Debe autenticar usuario con credenciales válidas")
    void shouldAuthenticateWithValidCredentials() {
        // Given
        UUID userId = UUID.randomUUID();
        String username = "john";
        String password = "Pass1234!";
        String hashedPassword = "$2a$12$hash";

        User user = new User(userId, username, hashedPassword, Set.of(Role.USER));
        UserLoginDto dto = new UserLoginDto(username, password, Set.of(Role.USER));

        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));
        when(passwordEncoder.verify(password, hashedPassword)).thenReturn(true);

        // When
        AuthenticatedUserDto result = validationUser.authenticate(dto);

        // Then
        assertNotNull(result);
        assertEquals(userId, result.id());
        assertEquals(username, result.username());
        assertTrue(result.roles().contains(Role.USER));

        verify(userRepository).findByUsername(username);
        verify(passwordEncoder).verify(password, hashedPassword);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el usuario no existe")
    void shouldThrowExceptionWhenUserNotFound() {
        // Given
        UserLoginDto dto = new UserLoginDto("nonexistent", "Pass1234!", Set.of(Role.USER));
        when(userRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        // When & Then
        AuthenticationFailedException exception = assertThrows(
            AuthenticationFailedException.class,
            () -> validationUser.authenticate(dto)
        );

        assertEquals("Invalid Credentials", exception.getMessage());
        verify(passwordEncoder, never()).verify(anyString(), anyString());
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando la contraseña es incorrecta")
    void shouldThrowExceptionWhenPasswordIsWrong() {
        // Given
        User user = new User(UUID.randomUUID(), "john", "$2a$12$hash", Set.of(Role.USER));
        UserLoginDto dto = new UserLoginDto("john", "WrongPassword", Set.of(Role.USER));

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(passwordEncoder.verify("WrongPassword", "$2a$12$hash")).thenReturn(false);

        // When & Then
        AuthenticationFailedException exception = assertThrows(
            AuthenticationFailedException.class,
            () -> validationUser.authenticate(dto)
        );

        assertEquals("Invalid Credentials", exception.getMessage());
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando username es null")
    void shouldThrowExceptionWhenUsernameIsNull() {
        // Given
        UserLoginDto dto = new UserLoginDto(null, "Pass1234!", Set.of(Role.USER));

        // When & Then
        assertThrows(IllegalArgumentException.class,
            () -> validationUser.authenticate(dto));
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando password es null")
    void shouldThrowExceptionWhenPasswordIsNull() {
        // Given
        UserLoginDto dto = new UserLoginDto("john", null, Set.of(Role.USER));

        // When & Then
        assertThrows(IllegalArgumentException.class,
            () -> validationUser.authenticate(dto));
    }
}
```

#### PASO 5: Integration Test (Web)

Crear configuración de test: `web/src/test/resources/application-test.properties`:

```properties
# Base de datos H2 en memoria para tests
spring.datasource.url=jdbc:h2:mem:testdb
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

# JPA
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect

# Flyway - Deshabilitar para tests
spring.flyway.enabled=false

# Logging
logging.level.org.onionArch=DEBUG
```

Agregar H2 al `web/pom.xml`:

```xml
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>test</scope>
</dependency>
```

Crear `web/src/test/java/org/onionArch/login/web/rest/controller/UserControllerIntegrationTest.java`:

```java
package org.onionArch.login.web.rest.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.onionArch.login.web.rest.dto.RegisterRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional  // Rollback después de cada test
@DisplayName("UserController Integration Tests")
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("POST /api/users - Debe registrar un nuevo usuario")
    void shouldRegisterNewUser() throws Exception {
        // Given
        RegisterRequest request = new RegisterRequest(
            "newuser",
            "Password123!",
            Set.of("USER")
        );

        // When & Then
        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("newuser"))
                .andExpect(jsonPath("$.roles[0]").value("USER"));
    }

    @Test
    @DisplayName("POST /api/users - Debe retornar 409 cuando el usuario ya existe")
    void shouldReturn409WhenUserAlreadyExists() throws Exception {
        // Given - Registrar usuario primero
        RegisterRequest request = new RegisterRequest("duplicate", "Pass123!", Set.of("USER"));
        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // When & Then - Intentar registrar de nuevo
        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("GET /api/users/{username} - Debe obtener usuario con autenticación")
    void shouldGetUserWithBasicAuth() throws Exception {
        // Given - Registrar usuario
        RegisterRequest request = new RegisterRequest("authtest", "Pass123!", Set.of("USER"));
        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // When & Then - Obtener con autenticación
        mockMvc.perform(get("/api/users/authtest")
                .with(httpBasic("authtest", "Pass123!")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("authtest"));
    }

    @Test
    @DisplayName("GET /api/users/{username} - Debe retornar 401 sin autenticación")
    void shouldReturn401WithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/users/someone"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/users/{username} - Debe retornar 401 con credenciales incorrectas")
    void shouldReturn401WithWrongCredentials() throws Exception {
        // Given - Registrar usuario
        RegisterRequest request = new RegisterRequest("john", "Pass123!", Set.of("USER"));
        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // When & Then - Intentar con password incorrecta
        mockMvc.perform(get("/api/users/john")
                .with(httpBasic("john", "WrongPassword")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /api/users - Debe registrar usuario con múltiples roles")
    void shouldRegisterUserWithMultipleRoles() throws Exception {
        // Given
        RegisterRequest request = new RegisterRequest(
            "admin",
            "AdminPass123!",
            Set.of("ADMIN", "USER", "MANAGER")
        );

        // When & Then
        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.roles.length()").value(3));
    }
}
```

#### PASO 6: Ejecutar tests

```bash
# Todos los tests
mvn test

# Solo de un módulo
mvn test -pl domain
mvn test -pl application
mvn test -pl web

# Con reporte de cobertura
mvn test jacoco:report

# Ejecutar un test específico
mvn test -Dtest=UserTest
mvn test -Dtest=UserControllerIntegrationTest
```

#### PASO 7: Configurar JaCoCo para cobertura

En `pom.xml` principal:

```xml
<build>
    <plugins>
        <!-- Plugin de JaCoCo para cobertura de código -->
        <plugin>
            <groupId>org.jacoco</groupId>
            <artifactId>jacoco-maven-plugin</artifactId>
            <version>0.8.11</version>
            <executions>
                <execution>
                    <id>prepare-agent</id>
                    <goals>
                        <goal>prepare-agent</goal>
                    </goals>
                </execution>
                <execution>
                    <id>report</id>
                    <phase>test</phase>
                    <goals>
                        <goal>report</goal>
                    </goals>
                </execution>
                <execution>
                    <id>jacoco-check</id>
                    <goals>
                        <goal>check</goal>
                    </goals>
                    <configuration>
                        <rules>
                            <rule>
                                <element>PACKAGE</element>
                                <limits>
                                    <limit>
                                        <counter>LINE</counter>
                                        <value>COVEREDRATIO</value>
                                        <minimum>0.60</minimum>
                                    </limit>
                                </limits>
                            </rule>
                        </rules>
                    </configuration>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

El reporte estará en: `target/site/jacoco/index.html`

Abrirlo en el navegador para ver la cobertura visual.

#### Tiempo estimado: 16 horas

---

## 🔴 ISSUE CRÍTICO #9: Sin Manejo Global de Excepciones

### ¿Qué está mal?
Actualmente en `UserController`:
```java
catch (RuntimeException e) {
    return ResponseEntity.notFound().build();
}
```

Esto:
- Oculta errores
- No hay logging
- Respuestas inconsistentes
- No diferencia entre tipos de errores

### Paso a paso para resolver:

#### PASO 1: Crear clase de respuesta de error

Crear `web/src/main/java/org/onionArch/login/web/rest/dto/ErrorResponse.java`:

```java
package org.onionArch.login.web.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public record ErrorResponse(
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    LocalDateTime timestamp,
    int status,
    String error,
    String message,
    String path
) {
    public ErrorResponse(int status, String error, String message, String path) {
        this(LocalDateTime.now(), status, error, message, path);
    }
}
```

#### PASO 2: Crear GlobalExceptionHandler

Crear directorio: `web/src/main/java/org/onionArch/login/web/rest/exception/`

Crear `web/src/main/java/org/onionArch/login/web/rest/exception/GlobalExceptionHandler.java`:

```java
package org.onionArch.login.web.rest.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.onionArch.login.domain.Exceptions.AuthenticationFailedException;
import org.onionArch.login.domain.Exceptions.UserAlreadyExistsException;
import org.onionArch.login.web.rest.dto.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUserAlreadyExists(
            UserAlreadyExistsException ex,
            HttpServletRequest request) {

        log.warn("User already exists: {}", ex.getMessage());

        ErrorResponse error = new ErrorResponse(
            HttpStatus.CONFLICT.value(),
            "Conflict",
            ex.getMessage(),
            request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationFailed(
            AuthenticationFailedException ex,
            HttpServletRequest request) {

        log.warn("Authentication failed: {} from IP: {}",
            ex.getMessage(), request.getRemoteAddr());

        ErrorResponse error = new ErrorResponse(
            HttpStatus.UNAUTHORIZED.value(),
            "Unauthorized",
            ex.getMessage(),
            request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleSpringAuthenticationException(
            AuthenticationException ex,
            HttpServletRequest request) {

        log.warn("Spring Security authentication failed: {}", ex.getMessage());

        ErrorResponse error = new ErrorResponse(
            HttpStatus.UNAUTHORIZED.value(),
            "Unauthorized",
            "Invalid credentials",
            request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request) {

        log.warn("Invalid argument: {}", ex.getMessage());

        ErrorResponse error = new ErrorResponse(
            HttpStatus.BAD_REQUEST.value(),
            "Bad Request",
            ex.getMessage(),
            request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        String message = ex.getBindingResult()
            .getFieldErrors()
            .stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .reduce((a, b) -> a + "; " + b)
            .orElse("Validation failed");

        log.warn("Validation failed: {}", message);

        ErrorResponse error = new ErrorResponse(
            HttpStatus.BAD_REQUEST.value(),
            "Validation Error",
            message,
            request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {

        log.error("Unexpected error occurred", ex);

        ErrorResponse error = new ErrorResponse(
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            "Internal Server Error",
            "An unexpected error occurred. Please contact support.",
            request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
```

#### PASO 3: Actualizar el controlador

En `UserController.java`, **eliminar** los bloques try-catch:

**Antes:**
```java
@GetMapping("/{username}")
public ResponseEntity<UserResponse> load(@PathVariable String username) {
    try {
        User user = userService.loadUser(username);
        return ResponseEntity.ok(new UserResponse(...));
    } catch (RuntimeException e) {
        return ResponseEntity.notFound().build();
    }
}
```

**Después:**
```java
@GetMapping("/{username}")
public ResponseEntity<UserResponse> load(@PathVariable String username) {
    // Eliminar el try-catch
    // El GlobalExceptionHandler manejará las excepciones automáticamente

    User user = userService.loadUser(username);

    return ResponseEntity.ok(new UserResponse(
        user.getUsername(),
        user.getRoles().stream().map(Enum::name).collect(Collectors.toSet())
    ));
}
```

#### PASO 4: Agregar logging en toda la aplicación

Agregar Lombok al `pom.xml` principal (si no está):

```xml
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <optional>true</optional>
</dependency>
```

Agregar `@Slf4j` a las clases que necesiten logging:

```java
@Slf4j  // Genera automáticamente: private static final Logger log = ...
public class RegisterUser {
    // ...

    public void register(UserLoginDto dto) {
        log.info("Attempting to register user: {}", dto.username);

        if (userRepo.findByUsername(dto.username).isPresent()) {
            log.warn("Registration failed: user already exists: {}", dto.username);
            throw new UserAlreadyExistsException(...);
        }

        userRepo.save(user);
        log.info("User registered successfully: {}", dto.username);
    }
}
```

#### PASO 5: Ejemplo de respuestas de error consistentes

**Usuario ya existe (409):**
```json
{
  "timestamp": "2025-11-14T10:30:00",
  "status": 409,
  "error": "Conflict",
  "message": "User already exist: john",
  "path": "/api/users"
}
```

**Credenciales inválidas (401):**
```json
{
  "timestamp": "2025-11-14T10:31:00",
  "status": 401,
  "error": "Unauthorized",
  "message": "Invalid Credentials",
  "path": "/api/users/login"
}
```

**Validación fallida (400):**
```json
{
  "timestamp": "2025-11-14T10:32:00",
  "status": 400,
  "error": "Validation Error",
  "message": "username: must not be blank; password: must be at least 8 characters",
  "path": "/api/users"
}
```

**Error inesperado (500):**
```json
{
  "timestamp": "2025-11-14T10:33:00",
  "status": 500,
  "error": "Internal Server Error",
  "message": "An unexpected error occurred. Please contact support.",
  "path": "/api/users"
}
```

#### Tiempo estimado: 3 horas

---

## RESUMEN DE PRIORIDADES Y TIEMPOS

| # | Issue | Tiempo | Criticidad | Dependencias |
|---|-------|--------|------------|--------------|
| 1 | PasswordEncoder implementado | 2h | 🔴 BLOQUEANTE | Ninguna |
| 7 | Component Scanning | 0.5h | 🔴 BLOQUEANTE | Ninguna |
| 2 | Hashear contraseñas | 1h | 🔴 BLOQUEANTE | #1 |
| 3 | Spring Security | 4h | 🔴 BLOQUEANTE | #1, #7 |
| 4 | Credenciales externalizadas | 1h | 🔴 CRÍTICO | Ninguna |
| 5 | UserRepository duplicado | 2h | 🔴 CRÍTICO | Ninguna |
| 6 | ddl-auto=validate + perfiles | 1h | 🟡 ALTO | #4 |
| 9 | Manejo global de excepciones | 3h | 🟡 ALTO | Ninguna |
| 8 | Tests básicos | 16h | 🔴 CRÍTICO | Todos los anteriores |

### Orden de implementación recomendado:

**Día 1 (8 horas):**
1. Component Scanning (0.5h)
2. PasswordEncoder (2h)
3. Credenciales externalizadas (1h)
4. UserRepository duplicado (2h)
5. Hashear contraseñas (1h)
6. ddl-auto + perfiles (1h)
**Restante: 0.5h buffer**

**Día 2 (8 horas):**
7. Spring Security (4h)
8. Manejo global de excepciones (3h)
**Restante: 1h para ajustes y pruebas manuales**

**Día 3-4 (16 horas):**
9. Tests completos (16h)

**TOTAL: 30.5 horas = ~4 días de trabajo**

---

## CHECKLIST FINAL

Antes de pasar a staging, verificar:

- [ ] PasswordEncoder implementado con BCrypt
- [ ] Contraseñas se hashean antes de guardar
- [ ] Spring Security configurado con Basic Auth
- [ ] Component scanning correcto
- [ ] Credenciales en variables de entorno
- [ ] UserRepository solo en domain
- [ ] Perfiles dev/staging/prod configurados
- [ ] ddl-auto=validate en prod
- [ ] Manejo global de excepciones
- [ ] Logging implementado
- [ ] Tests con >= 60% cobertura
- [ ] Integration tests pasando
- [ ] Swagger funcional
- [ ] README.md actualizado

---

## RECURSOS ADICIONALES

- [Spring Security Documentation](https://docs.spring.io/spring-security/reference/index.html)
- [BCrypt Best Practices](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)
- [Clean Architecture](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
- [JUnit 5 User Guide](https://junit.org/junit5/docs/current/user-guide/)
- [Mockito Documentation](https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html)

---

**Documento creado:** 2025-11-14
**Última actualización:** 2025-11-14
**Autor:** Claude Code - Análisis Arquitectónico
