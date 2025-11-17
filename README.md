# Login Service - Clean Architecture

A Spring Boot authentication service implementing Clean/Onion Architecture with multiple password encoding strategies.

## Architecture

This project follows **Clean Architecture (Onion Architecture)** principles with the following layers:


![Logo de ejemplo](https://miro.medium.com/v2/resize:fit:640/format:webp/1*0Pg6_UsaKiiEqUV3kf2HXg.png)

```

┌─────────────────────────────────────┐
│           WEB (Presentation)        │  ← Controllers, DTOs, Exception Handlers
├─────────────────────────────────────┤
│        INFRASTRUCTURE               │  ← JPA, Security, External Services
├─────────────────────────────────────┤
│          APPLICATION                │  ← Use Cases, Application Services
├─────────────────────────────────────┤
│            DOMAIN (Core)            │  ← Model, Repositories (interfaces)
└─────────────────────────────────────┘
```

### Module Structure

- **domain**: Core business entities and repository interfaces
- **application**: Use cases and application services
- **infrastructure**: JPA implementations, Spring Security configuration
- **web**: REST controllers, DTOs, exception handlers

## Technologies

- **Java 21**
- **Spring Boot 3.3.4**
- **Spring Security** - Authentication & Authorization
- **Spring Data JPA** - Data persistence
- **PostgreSQL** - Database
- **Lombok** - Reduce boilerplate code
- **Swagger/OpenAPI** - API documentation
- **Docker** - Database containerization

## Password Encoding Strategies

The application supports **multiple password encoding algorithms** via Spring Profiles:

- **Argon2** (Profile: `Argon2`) - Modern, recommended for production
- **BCrypt** (Profile: `BCrypt`) - Industry standard
- **PBKDF2** (Profile: `PBKDF2`) - NIST recommended

### Switching Password Encoders

Simply change the active profile in `application.properties`:

```properties
spring.profiles.active=Argon2  # Use Argon2
# spring.profiles.active=BCrypt  # Use BCrypt
# spring.profiles.active=PBKDF2  # Use PBKDF2
```

**No code changes required!** The `SecurityConfig` automatically uses the encoder based on the active profile.

## Prerequisites

- **Java 21** or higher
- **Maven 3.8+**
- **Docker** (for PostgreSQL)
- **IntelliJ IDEA** (recommended) or any Java IDE

## Setup & Installation

### 1. Clone the repository

```bash
git clone <your-repo-url>
cd login-service
```

### 2. Start PostgreSQL

```bash
cd web/src/main/resources
docker-compose up -d
```

This will start PostgreSQL on `localhost:5432` with database `authdb`.

### 3. Configure application

Edit `web/src/main/resources/application.properties`:

```properties
# Database configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/authdb
spring.datasource.username=authuser
spring.datasource.password=authpass

# JPA configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# Server configuration
server.port=8080

# Active password encoding profile (Argon2, BCrypt, or PBKDF2)
spring.profiles.active=Argon2
```

### 4. Build the project

```bash
mvn clean install
```

### 5. Run the application

```bash
cd web
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

## API Endpoints

### Register User

```http
POST /api/users/register
Content-Type: application/json

{
  "username": "testuser",
  "password": "securePassword123",
  "roles": ["USER"]
}
```

**Response (201 Created):**
```json
{
  "username": "testuser",
  "roles": ["USER"]
}
```

### Get User by Username

```http
GET /api/users/load/{username}
```

**Response (200 OK):**
```json
{
  "username": "testuser",
  "roles": ["USER"]
}
```

## API Documentation

Once the application is running, access Swagger UI at:

```
http://localhost:8080/swagger-ui.html
```

## Database Schema

The application automatically creates the following tables:

- **users**: Stores user information (id, username, password)
- **user_roles**: Stores user roles (user_id, role)

## Project Structure

```
login-service/
├── domain/
│   └── src/main/java/org/onionArch/login/domain/
│       ├── model/           # Domain entities (User, Role)
│       ├── repository/      # Repository interfaces
│       └── Exceptions/      # Domain exceptions
├── application/
│   └── src/main/java/org/onionArch/login/application/
│       ├── dto/             # Application DTOs
│       ├── service/         # Application service interfaces
│       └── usecases/        # Use case implementations
├── infrastructure/
│   └── src/main/java/org/onionArch/login/infraestructure/
│       ├── adapter/         # Repository adapters
│       ├── config/          # Application configuration
│       ├── entity/          # JPA entities
│       ├── repository/      # JPA repositories
│       ├── security/        # Security configuration & encoders
│       └── service/         # Service implementations
└── web/
    └── src/main/java/org/onionArch/login/web/
        ├── rest/
        │   ├── controller/  # REST controllers
        │   └── dto/         # Web DTOs
        └── exception/       # Exception handlers
```

## Security Configuration

- **CSRF**: Disabled (for API usage)
- **Public endpoints**: `/api/users/register`, `/api/users/load/**`, `/swagger-ui/**`
- **Protected endpoints**: All other endpoints require authentication

## Development

### IntelliJ IDEA Setup

1. **File** → **Open** → Select the `login-service` directory
2. **File** → **Project Structure**
   - **Project SDK**: Java 21
   - **Language level**: 21
3. **Maven** panel → **Reload All Maven Projects**

### Running Tests

```bash
mvn test
```

## Troubleshooting

### IntelliJ shows "JDK 0" error

1. **File** → **Project Structure** → **Project**
2. Set **SDK** to Java 21
3. **Maven** panel → **Reload All Maven Projects**
4. If issue persists: **File** → **Invalidate Caches** → **Invalidate and Restart**

### Docker PostgreSQL not starting

```bash
# Check if port 5432 is already in use
docker ps -a

# Remove existing container
docker rm -f auth-postgres

# Start fresh
cd web/src/main/resources
docker-compose up -d
```

### Maven build fails with file locking issues

Close all running Maven processes and try again:
```bash
# Kill all Java processes (Windows)
taskkill /F /IM java.exe

# Or restart your IDE
```

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

This project is licensed under the MIT License.

## Authors

Luz Amanda Quilindo Celis

---

**Built with Clean Architecture principles and Spring Boot**
