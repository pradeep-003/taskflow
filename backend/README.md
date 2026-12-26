# TaskFlow API

## Overview

TaskFlow is a Java 17/Spring Boot REST API for private, personal task management. It supports account registration, JWT login, and task operations that are strictly scoped to the authenticated user.

## Technology

- Java 17, Maven Wrapper 3.9.12, Spring Boot 3.5.16
- Spring MVC, Spring Data JPA, Validation, Security, OAuth2 Resource Server
- H2 for development/testing; PostgreSQL for production
- Springdoc OpenAPI 2.8.13, JUnit 5, MockMvc, and Spring Security Test

## Architecture

Controllers are intentionally thin and only translate HTTP requests into service calls. Services contain validation beyond bean constraints, task ownership checks, pagination/filtering rules, and transactions. Repositories use JPA entities and never expose them to the API. JWT subjects are normalized email addresses; no client-supplied user ID participates in authorization.

```text
src/main/java/com/taskflow
├── config/       JWT, CORS, security, OpenAPI
├── controller/   HTTP API endpoints
├── dto/          request and response contracts
├── entity/       User and Task JPA models
├── repository/   data access
├── service/      application business logic
├── security/     token creation and security adapters
└── exception/    stable JSON error handling
```

## Local setup (Windows PowerShell)

Java 17 is required. Set it for the current terminal only, then use the committed wrapper:

```powershell
cd backend
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

The default `dev` profile uses `./data/taskflow` as an H2 file database, starts on port 8080, enables Swagger, permits `http://localhost:5173` for CORS, and disables the H2 console. If `JWT_SECRET` is not supplied, a fresh, secure development signing key is generated at startup. Restarting then invalidates existing development tokens.

Swagger UI: `http://localhost:8080/swagger-ui/index.html`

OpenAPI document: `http://localhost:8080/v3/api-docs`

## Authentication flow

1. `POST /api/v1/auth/register` or `POST /api/v1/auth/login` returns an `accessToken` lasting 3,600 seconds.
2. The frontend stores it appropriately and sends `Authorization: Bearer <accessToken>` with protected requests.
3. Swagger supports the same flow through its **Authorize** button.

Passwords are BCrypt encoded and never returned. Tokens are HS256 signed, include issuer, subject, issued-at, and expiry claims, and are validated by the resource server.

## API contract for a frontend

| Method | Path | Authentication | Purpose |
| --- | --- | --- | --- |
| POST | `/api/v1/auth/register` | No | Create account, returns `AuthResponse` |
| POST | `/api/v1/auth/login` | No | Log in, returns `AuthResponse` |
| GET | `/api/v1/auth/me` | Bearer | Current public user |
| GET | `/api/v1/health` | No | `{ "status": "UP" }` |
| GET | `/api/v1/tasks` | Bearer | Paginated own tasks |
| POST | `/api/v1/tasks` | Bearer | Create own task |
| GET/PUT/DELETE | `/api/v1/tasks/{id}` | Bearer | Read, replace, delete own task |
| PATCH | `/api/v1/tasks/{id}/status` | Bearer | Change own status |
| GET | `/api/v1/dashboard/stats` | Bearer | Own task counters |

`GET /api/v1/tasks` accepts optional `search`, `status`, `priority`, `page` (default `0`), `size` (default `10`, maximum `100`), `sortBy` (one of `title`, `description`, `status`, `priority`, `dueDate`, `createdAt`, `updatedAt`), and `sortDirection` (`asc` or `desc`, default `desc`). Its body is always:

```json
{"content": [], "page": 0, "size": 10, "totalElements": 0, "totalPages": 0, "first": true, "last": true}
```

Task create/replace requests use `title`, optional `description`, required `status` (`TODO`, `IN_PROGRESS`, `COMPLETED`), required `priority` (`LOW`, `MEDIUM`, `HIGH`), and optional ISO `dueDate`. A status patch body is `{ "status": "COMPLETED" }`. Validation, malformed input, and authorization errors use `{ timestamp, status, message, path, errors }`.

## Production and Docker

Copy the names in `.env.example` into your deployment environment; Spring Boot does not automatically read `.env` files. For a local PowerShell production-style session:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'prod'
$env:DB_URL = 'jdbc:postgresql://host/database?sslmode=require'
$env:DB_USERNAME = 'user'
$env:DB_PASSWORD = 'password'
$env:JWT_SECRET = 'base64-encoded-32-or-more-byte-secret'
$env:CORS_ALLOWED_ORIGINS = 'https://your-frontend.example.com'
$env:PORT = '8080'
.\mvnw.cmd spring-boot:run
```

The `prod` profile uses PostgreSQL and requires database variables, `JWT_SECRET`, and `CORS_ALLOWED_ORIGINS`; Swagger is off unless `SWAGGER_ENABLED=true`. It is prepared for Render with a Neon PostgreSQL JDBC URL. `ddl-auto=update` is intentional for this small portfolio project; introduce Flyway migrations before a larger production rollout.

Build and run the container with:

```powershell
docker build -t taskflow-api .
docker run --rm -p 8080:8080 --env-file .env taskflow-api
```

The Dockerfile builds with Java 17 and runs a Java 17 JRE as a non-root user.

## Tests and build

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

Tests use an isolated in-memory H2 database and cover context startup, registration, duplicate email handling, login failures, JWT protection, task CRUD/status changes, invalid input, user isolation, dashboard statistics, search, and filtering.
