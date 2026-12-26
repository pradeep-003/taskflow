# TaskFlow

![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?logo=springboot&logoColor=white) ![React](https://img.shields.io/badge/React-19-149ECA?logo=react&logoColor=white) ![TypeScript](https://img.shields.io/badge/TypeScript-5.9-3178C6?logo=typescript&logoColor=white) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-production-4169E1?logo=postgresql&logoColor=white)

A full-stack personal task manager built with Java 17, Spring Boot, React, TypeScript, PostgreSQL, and JWT authentication. Organize work with private tasks, search and filters, and an overview of real task progress.

## Features

- Register and sign in with stateless JWT authentication and BCrypt password hashing.
- Create, edit, delete, search, sort, and paginate tasks; filter by status and priority.
- View task statistics, completion progress, recent tasks, and upcoming deadlines.
- Explore an isolated demo account created through the real API.
- Responsive interface, accessible dialogs, validation, and loading and error states.

## Architecture

```mermaid
flowchart LR
  Browser[React + TypeScript] -->|HTTPS / JSON + Bearer JWT| API[Spring Boot API]
  API --> Security[Spring Security + JWT]
  API --> Services[Services and ownership checks]
  Services --> JPA[Spring Data JPA]
  JPA --> DB[(PostgreSQL / local H2)]
```

The frontend uses React Router, Axios and TanStack Query. The backend separates controllers, DTOs, services, repositories and entities. `TaskDashboard.tsx` calls `taskService.ts` through TanStack Query; the service maps typed task operations to Spring Boot REST endpoints.

**Review the code:** [TaskController.java](backend/src/main/java/com/taskflow/controller/TaskController.java) · [TaskDashboard.tsx](frontend/src/pages/TaskDashboard.tsx) · [taskService.ts](frontend/src/services/taskService.ts)

```text
TaskFlow/
├── backend/          Spring Boot API, Maven Wrapper, Dockerfile
│   └── src/          controllers, DTOs, services, JPA, security, tests
├── frontend/         Vite React app, lockfile, Vercel configuration
│   └── src/          pages, components, services, context, types
└── README.md
```

## Database and authentication

`users` contains `id`, `name`, unique normalized `email`, BCrypt `password`, and `created_at`. `tasks` contains `id`, `title`, optional `description`, `status`, `priority`, optional `due_date`, timestamps, and `user_id` (many tasks to one user). Status and priority are stored as strings; user and status indexes support task queries.

Registration and login return a one-hour JWT. The frontend keeps it in sessionStorage for the current tab and sends it as `Authorization: Bearer <token>`. Spring Security validates the token and services scope task queries to its authenticated subject. Password hashes are never returned.

## API

All paths start with `/api/v1`; protected endpoints require a bearer token.

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/auth/register`, `/auth/login` | Create account or sign in |
| GET | `/auth/me` | Current user |
| GET | `/health` | Public health check |
| GET, POST | `/tasks` | List or create tasks |
| GET, PUT, DELETE | `/tasks/{id}` | Read, replace or delete own task |
| PATCH | `/tasks/{id}/status` | Change status |
| GET | `/dashboard/stats` | Task counts |

The list supports `search`, `status`, `priority`, `page`, `size`, `sortBy`, and `sortDirection`. See [backend documentation](backend/README.md) and the development Swagger UI at `http://localhost:8080/swagger-ui/index.html` for details.

## Run locally on Windows

Java 17 and Node.js 22 are required. In PowerShell:

```powershell
cd backend
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd spring-boot:run
```

In a second terminal:

```powershell
cd frontend
npm ci --include=dev
npm run dev
```

Visit `http://localhost:5173`. Development uses file-based H2 and permits that origin. If no development JWT secret is provided, restart invalidates existing tokens.

## Configuration

Production backend variables: `SPRING_PROFILES_ACTIVE=prod`, `DB_URL` (JDBC PostgreSQL URL), `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (Base64 of at least 32 random bytes), `CORS_ALLOWED_ORIGINS` (comma-separated exact origins), and `PORT`. Swagger is disabled unless `SWAGGER_ENABLED=true`. The frontend uses `VITE_API_BASE_URL`, including `/api/v1`, at build time. See the `.env.example` files. Spring Boot does not automatically load `.env`; use the host's environment settings. Never commit credentials.

## Test and build

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd package
cd ..\frontend
npm run typecheck
npm run lint
npm run build
```

## Deployment and limitations

The planned deployment uses Vercel for the Vite frontend, Render's Docker web service for the Java 17 API, and Neon PostgreSQL for persistent data. Vercel's SPA rewrite is in `frontend/vercel.json`; the backend Docker image runs as a non-root user. Supply the real Render API URL to the frontend build and the exact Vercel origin to backend CORS. No live URL has been verified yet.

The single-instance in-memory limiter permits at most five registrations and 20 logins per client address per minute, with global caps of 30 registrations and 200 logins per minute. API write bodies are capped at 16 KiB. Limits reset on restart and are not shared across instances. The limiter intentionally does not trust user-supplied forwarded headers; behind a proxy, users may share a bucket. Distributed attackers and restart cycles can bypass these limits, so public use needs trusted edge controls, monitoring and a demo-account cleanup policy. Demo accounts persist in the database.

Browser-accessible sessionStorage has XSS risk; an HttpOnly cookie approach requires a different backend design. Production currently uses Hibernate `ddl-auto=update`; use managed migrations such as Flyway for a larger deployment. Free hosting has quotas and cold starts; Render free services sleep after inactivity, and Vercel Hobby is for personal, non-commercial projects. See [Render free instances](https://render.com/docs/free), [Neon pricing](https://neon.com/pricing), and [Vercel Hobby](https://vercel.com/docs/plans/hobby) for current terms.
