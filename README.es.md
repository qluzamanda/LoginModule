# Login Service - Arquitectura Limpia

Un servicio de autenticación con Spring Boot implementando Arquitectura Limpia/Cebolla con múltiples estrategias de codificación de contraseñas.

## Arquitectura

Este proyecto sigue los principios de **Arquitectura Limpia (Arquitectura Cebolla)** con las siguientes capas:

```
┌─────────────────────────────────────┐
│           WEB (Presentación)        │  ← Controllers, DTOs, Manejadores de Excepciones
├─────────────────────────────────────┤
│        INFRASTRUCTURE               │  ← JPA, Security, Servicios Externos
├─────────────────────────────────────┤
│          APPLICATION                │  ← Casos de Uso, Servicios de Aplicación
├─────────────────────────────────────┤
│            DOMAIN (Núcleo)          │  ← Entidades, Repositorios (interfaces)
└─────────────────────────────────────┘
```

### Estructura de Módulos

- **domain**: Entidades de negocio e interfaces de repositorio
- **application**: Casos de uso y servicios de aplicación
- **infrastructure**: Implementaciones JPA, configuración de Spring Security
- **web**: Controladores REST, DTOs, manejadores de excepciones

## Tecnologías

- **Java 21**
- **Spring Boot 3.3.4**
- **Spring Security** - Autenticación y Autorización
- **Spring Data JPA** - Persistencia de datos
- **PostgreSQL** - Base de datos
- **Lombok** - Reducir código repetitivo
- **Swagger/OpenAPI** - Documentación de API
- **Docker** - Contenedorización de base de datos

## Estrategias de Codificación de Contraseñas

La aplicación soporta **múltiples algoritmos de codificación** mediante Perfiles de Spring:

- **Argon2** (Perfil: `Argon2`) - Moderno, recomendado para producción
- **BCrypt** (Perfil: `BCrypt`) - Estándar de la industria
- **PBKDF2** (Perfil: `PBKDF2`) - Recomendado por NIST

### Cambiar el Codificador de Contraseñas

Simplemente cambia el perfil activo en `application.properties`:

```properties
spring.profiles.active=Argon2  # Usar Argon2
# spring.profiles.active=BCrypt  # Usar BCrypt
# spring.profiles.active=PBKDF2  # Usar PBKDF2
```

**¡No se requieren cambios en el código!** El `SecurityConfig` usa automáticamente el codificador según el perfil activo.

## Prerequisitos

- **Java 21** o superior
- **Maven 3.8+**
- **Docker** (para PostgreSQL)
- **IntelliJ IDEA** (recomendado) o cualquier IDE Java

## Configuración e Instalación

### 1. Clonar el repositorio

```bash
git clone <url-de-tu-repo>
cd login-service
```

### 2. Iniciar PostgreSQL

```bash
cd web/src/main/resources
docker-compose up -d
```

Esto iniciará PostgreSQL en `localhost:5432` con la base de datos `authdb`.

### 3. Configurar la aplicación

Edita `web/src/main/resources/application.properties`:

```properties
# Configuración de base de datos
spring.datasource.url=jdbc:postgresql://localhost:5432/authdb
spring.datasource.username=authuser
spring.datasource.password=authpass

# Configuración JPA
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# Configuración del servidor
server.port=8080

# Perfil de codificación de contraseñas activo (Argon2, BCrypt, o PBKDF2)
spring.profiles.active=Argon2
```

### 4. Compilar el proyecto

```bash
mvn clean install
```

### 5. Ejecutar la aplicación

```bash
cd web
mvn spring-boot:run
```

La aplicación se iniciará en `http://localhost:8080`

## Endpoints de la API

### Registrar Usuario

```http
POST /api/users/register
Content-Type: application/json

{
  "username": "testuser",
  "password": "securePassword123",
  "roles": ["USER"]
}
```

**Respuesta (201 Created):**
```json
{
  "username": "testuser",
  "roles": ["USER"]
}
```

### Obtener Usuario por Nombre de Usuario

```http
GET /api/users/load/{username}
```

**Respuesta (200 OK):**
```json
{
  "username": "testuser",
  "roles": ["USER"]
}
```

## Documentación de la API

Una vez que la aplicación esté corriendo, accede a Swagger UI en:

```
http://localhost:8080/swagger-ui.html
```

## Esquema de Base de Datos

La aplicación crea automáticamente las siguientes tablas:

- **users**: Almacena información de usuarios (id, username, password)
- **user_roles**: Almacena roles de usuarios (user_id, role)

## Estructura del Proyecto

```
login-service/
├── domain/
│   └── src/main/java/org/onionArch/login/domain/
│       ├── model/           # Entidades de dominio (User, Role)
│       ├── repository/      # Interfaces de repositorio
│       └── Exceptions/      # Excepciones de dominio
├── application/
│   └── src/main/java/org/onionArch/login/application/
│       ├── dto/             # DTOs de aplicación
│       ├── service/         # Interfaces de servicios de aplicación
│       └── usecases/        # Implementaciones de casos de uso
├── infrastructure/
│   └── src/main/java/org/onionArch/login/infraestructure/
│       ├── adapter/         # Adaptadores de repositorio
│       ├── config/          # Configuración de aplicación
│       ├── entity/          # Entidades JPA
│       ├── repository/      # Repositorios JPA
│       ├── security/        # Configuración de seguridad y codificadores
│       └── service/         # Implementaciones de servicios
└── web/
    └── src/main/java/org/onionArch/login/web/
        ├── rest/
        │   ├── controller/  # Controladores REST
        │   └── dto/         # DTOs web
        └── exception/       # Manejadores de excepciones
```

## Configuración de Seguridad

- **CSRF**: Deshabilitado (para uso de API)
- **Endpoints públicos**: `/api/users/register`, `/api/users/load/**`, `/swagger-ui/**`
- **Endpoints protegidos**: Todos los demás endpoints requieren autenticación

## Desarrollo

### Configuración de IntelliJ IDEA

1. **File** → **Open** → Selecciona el directorio `login-service`
2. **File** → **Project Structure**
   - **Project SDK**: Java 21
   - **Language level**: 21
3. Panel **Maven** → **Reload All Maven Projects**

### Ejecutar Pruebas

```bash
mvn test
```

## Solución de Problemas

### IntelliJ muestra error "JDK 0"

1. **File** → **Project Structure** → **Project**
2. Establece **SDK** a Java 21
3. Panel **Maven** → **Reload All Maven Projects**
4. Si el problema persiste: **File** → **Invalidate Caches** → **Invalidate and Restart**

### Docker PostgreSQL no inicia

```bash
# Verificar si el puerto 5432 ya está en uso
docker ps -a

# Eliminar contenedor existente
docker rm -f auth-postgres

# Iniciar desde cero
cd web/src/main/resources
docker-compose up -d
```

### La compilación de Maven falla con problemas de bloqueo de archivos

Cierra todos los procesos Maven en ejecución e intenta de nuevo:
```bash
# Matar todos los procesos Java (Windows)
taskkill /F /IM java.exe

# O reinicia tu IDE
```

## Contribuir

1. Haz fork del repositorio
2. Crea una rama de feature (`git checkout -b feature/caracteristica-increible`)
3. Confirma tus cambios (`git commit -m 'Agregar característica increíble'`)
4. Sube a la rama (`git push origin feature/caracteristica-increible`)
5. Abre un Pull Request

## Licencia

Este proyecto está licenciado bajo la Licencia MIT.

## Autores

- Tu Nombre - *Trabajo inicial*

---

**Construido con principios de Arquitectura Limpia y Spring Boot**
