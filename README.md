# SmartDesk Employee Support Ticket System

SmartDesk is a full-stack, role-based help-desk application for raising, assigning, tracking, and resolving employee support tickets.

## Screenshots

**Administrator dashboard**

![Administrator dashboard with ticket counts and recent tickets](docs/screenshots/dashboard.png)

**Ticket list with search and status filter**

![Ticket list showing priority and status for each ticket](docs/screenshots/tickets.png)

**Ticket details with conversation, actions and history**

![Support agent view of a ticket in progress](docs/screenshots/ticket-detail.png)

## Stack

| Layer | Technology |
| --- | --- |
| Backend | Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA |
| Security | Spring Security, BCrypt, JJWT access tokens, rotating opaque refresh tokens |
| Database | PostgreSQL 16, Flyway |
| Frontend | React 18, Vite, Material UI, TanStack Query, Axios |
| Tooling | Maven, npm, Docker Compose, Nginx, Springdoc OpenAPI |
| Tests | JUnit 5, AssertJ, Mockito, Jakarta Bean Validation, Vitest, React Testing Library, jsdom |

## Features

- Employee, support-agent, and administrator roles with role/ownership authorization.
- Account provisioning, one-time activation codes, promotion, account control, and administrator handover.
- JWT login with BCrypt passwords and hashed, revocable, rotating refresh tokens.
- Ticket creation, filtering, pagination, assignment, controlled status transitions, resolution, closing, and reopening.
- Comments, attachments (PDF/PNG/JPEG/DOCX/TXT, up to 10 MB), notifications, and audit histories.
- Flyway-managed PostgreSQL schema, OpenAPI/Swagger documentation, and a React UI.

## Architecture

```text
React/Vite -> JSON REST API + Bearer JWT -> Spring MVC controllers
                                             |
                                             v
                              services (workflow + authorization)
                                             |
                      Spring Data JPA repositories + file storage
                                             |
                                         PostgreSQL
```

This is a small monorepo. The Maven/Spring Boot project is in `backend/`, not at the repository root; the React application is in `frontend/`. Controllers exchange validated DTOs, services own workflow rules, repositories handle persistence, and Flyway owns schema evolution.

## Data model

| Table / entity | Purpose | Relationships |
| --- | --- | --- |
| `users` / `User` | Accounts, roles, activation and administrator state | Owns/handles tickets; creates accounts |
| `categories` / `Category` | Active ticket categories | Has many tickets |
| `tickets` / `Ticket` | Request, priority, status, resolution, timestamps | Employee, category, optional assigned agent |
| `comments` / `Comment` | Ticket discussion | Ticket and author |
| `attachments` / `Attachment` | Metadata for files stored on disk | Ticket and uploader |
| `notifications` / `Notification` | User alerts and read state | User and optional ticket |
| `status_history` / `StatusHistory` | Status-transition audit | Ticket and actor |
| `assignment_history` / `AssignmentHistory` | Assignment audit | Ticket, agent, assigning admin |
| `refresh_tokens` / `RefreshToken` | Hashed revocable session tokens | User |
| `role_change_history` / `RoleChangeHistory` | Promotion audit | User and administrator |
| `administrator_transfers` / `AdministratorTransfer` | Admin-control handover audit | Previous and new admin |

Enums: `Role`, `Priority`, `TicketStatus`, `AccountState`, `AdministratorState`, and `AdministratorTransferStatus`.

## API endpoints

All paths start with `/api/v1`. Except the health check and authentication routes, requests require `Authorization: Bearer <access-token>`.

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| GET | `/health` | Public | Check that the server is ready |
| POST | `/auth/activate` | Public | Activate a provisioned account |
| POST | `/auth/login` | Public | Issue access and refresh tokens |
| POST | `/auth/refresh` | Public | Rotate a refresh token |
| POST | `/auth/logout` | Public | Revoke a refresh token |
| GET | `/categories` | Authenticated | List active categories |
| POST | `/categories` | Admin | Create a category |
| GET | `/users` | Admin | Page through users |
| GET | `/users/agents` | Admin | List active support agents |
| POST | `/users` | Admin | Create a pending administrator |
| PATCH | `/users/{id}/active` | Admin | Enable/disable a non-admin account |
| POST | `/users/provision` | Admin | Provision employee/agent account |
| POST | `/users/{id}/activation-code` | Admin | Regenerate activation code |
| PATCH | `/users/{id}/promote` | Admin | Promote an eligible user to agent |
| GET | `/users/{id}/role-history` | Admin | Read role-change history |
| POST | `/admin-transfers` | Admin | Transfer administrator control |
| GET | `/admin-transfers` | Admin | Read transfer history |
| POST | `/tickets` | Employee | Create a ticket |
| GET | `/tickets` | Authenticated | List visible tickets with filters/paging |
| GET | `/tickets/stats` | Authenticated | Count visible tickets by status |
| GET | `/tickets/{id}` | Authorized participant/admin | Get ticket details/history |
| POST | `/tickets/{id}/assign` | Admin | Assign an active agent |
| POST | `/tickets/{id}/transition` | Employee/assigned agent | Apply an allowed status transition |
| POST | `/tickets/{id}/comments` | Authorized participant/admin | Add a comment |
| POST | `/tickets/{id}/attachments` | Authorized participant/admin | Upload an attachment |
| GET | `/attachments/{id}` | Authorized participant/admin | Download an attachment |
| GET | `/notifications` | Authenticated | List own notifications |
| GET | `/notifications/unread-count` | Authenticated | Count unread notifications |
| PATCH | `/notifications/{id}/read` | Owner | Mark notification read |

Swagger UI: `http://localhost:8081/swagger-ui/index.html` with the Compose stack.

## Local setup

### Docker Compose

1. Install Docker with Compose.
2. Copy `.env.example` to `.env` and replace `JWT_SECRET` with a random secret of at least 32 bytes (for example `openssl rand -base64 48`). Compose refuses to start without it. `.env.example` sets `SPRING_PROFILES_ACTIVE=dev` so demo accounts are created on your machine; remove that line (or leave it empty) for a real server.
3. Run `docker compose up --build` from the repository root.
4. Open `http://localhost:5173` (UI) or `http://localhost:8081/swagger-ui/index.html` (API docs).

Compose exposes PostgreSQL on host port `5433`, the API on `8081`, and the UI on `5173`. Database and attachment data use named volumes.

### Development mode

Requirements: Java 21, Maven 3.9+, Node.js/npm, and PostgreSQL 16 (or Docker).

Create the `.env` file first (`cp .env.example .env`, or copy it by hand on Windows) and set `JWT_SECRET` in it. Docker Compose reads the whole `docker-compose.yml`, so even `docker compose up postgres` fails with "Set JWT_SECRET in .env" if `.env` is missing or has no valid `JWT_SECRET`.

```bash
docker compose up postgres
```

Because Compose maps PostgreSQL to `5433`, set `DB_URL=jdbc:postgresql://localhost:5433/smartdesk` before starting the backend (or use a database on the default `5432`):

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

The `dev` profile creates the demo accounts and provides a throwaway JWT secret for the backend itself, so the backend needs no `JWT_SECRET`. The only extra setup is the `.env` file above, which Docker Compose needs for the database. Without the `dev` profile the backend will not start unless `JWT_SECRET` is set.

Then start the UI:

```bash
cd frontend
npm install
npm run dev
```

Run backend tests with `cd backend && mvn test`; build the UI with `cd frontend && npm run build`.

Demo accounts are created only when the `dev` profile is active: `employee@smartdesk.local`, `agent@smartdesk.local`, and `admin@smartdesk.local`, all with password `SmartDesk@123`. They are never created in any other profile, so never run production with `dev`.

### First administrator on a real server

A new server has no users, and only an administrator can create them. Start with an empty database (not one that was used with `dev`, because the demo accounts would still be in it) and set `ADMIN_EMAIL` and a private `ADMIN_PASSWORD`. The backend creates that administrator at startup if none exists. Sign in, then remove `ADMIN_PASSWORD` from the server settings. The app has no password-change screen yet, so keep the password safe.

### Environment variables

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/smartdesk` | PostgreSQL JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `smartdesk` | Database credentials |
| `JWT_SECRET` | none (required) | HMAC signing secret, at least 32 bytes; the app will not start without it unless the `dev` profile is active |
| `SPRING_PROFILES_ACTIVE` | empty | Set to `dev` locally for demo accounts and a dev secret |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` / `ADMIN_NAME` | empty / empty / `Administrator` | Creates the first administrator on a new server; ignored once one exists and in the `dev` profile |
| `JWT_ACCESS_MINUTES` / `JWT_REFRESH_DAYS` | `15` / `7` | Token lifetimes |
| `RATE_LIMIT_MAX_FAILURES` / `RATE_LIMIT_WINDOW_MINUTES` | `5` / `15` | Failed login or activation attempts allowed per account, and the time window in minutes |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | Website address allowed to call the API; the `dev` profile also allows any localhost port |
| `UPLOAD_DIR` | `./uploads` | Attachment directory |
| `PORT` | `8080` | API port |

Frontend variables are read when the UI is built, and anyone can see their values in the finished website:

| Variable | Default | Purpose |
| --- | --- | --- |
| `VITE_API_URL` | `http://localhost:8080/api/v1` | API address |
| `VITE_DEMO_EMPLOYEE_EMAIL` / `VITE_DEMO_AGENT_EMAIL` | empty | Demo accounts for the "Try as Employee" and "Try as Agent" buttons on the login page |
| `VITE_DEMO_PASSWORD` | empty | Password shared by those demo accounts; the buttons stay hidden without it. Never use an administrator's or a private password |

### Hosting

Host the UI as a static site (build in `frontend/`, publish `dist/`) and the API from `backend/Dockerfile`. `frontend/public/_redirects` lets Netlify open pages such as `/tickets` directly. Set `FRONTEND_ORIGIN` to the website address and `VITE_API_URL` to the API address ending in `/api/v1`. On hosting that puts unused servers to sleep, the login page wakes the server and shows a message while it starts.

## Automated tests

**123 automated tests passing: 69 backend tests and 54 frontend tests**, verified on 2026-12-31.

| Suite | Tests | Coverage |
| --- | ---: | --- |
| AdministratorTransferServiceTest | 3 | Administrator handover, session revocation, and ineligible successors |
| AuthValidationTest | 4 | Activation password and email validation, readable messages |
| AttemptLimitTest | 6 | Login and activation attempt limits |
| RefreshTokenTest | 2 | Refresh tokens work only once |
| DisableUserTest | 1 | Disabling an account cancels its sessions |
| FirstAdminSetupTest | 6 | Creating the first administrator on a new server |
| SecretsAndProfileTest | 5 | JWT secret checks and demo data only in the dev profile |
| SecurityConfigCorsTest | 3 | Allowed browser origins, with localhost only in the dev profile |
| HealthControllerTest | 1 | Health check without login or database |
| ErrorPageSecurityTest | 2 | Error page access without login |
| ApiExceptionHandlerTest | 9 | Error status codes and messages without internal details |
| LazyProxyAccessTest | 3 | Reading related records that load on demand |
| PromotedAgentTicketsTest | 10 | Tickets created before a promotion to support agent |
| TicketAuthorizationTest | 5 | Owner and assigned-agent access restrictions |
| NotificationControllerTest | 4 | Ticket IDs in notification responses, null-ticket alerts, and ownership |
| TicketWorkflowTest | 5 | Resolution, required explanation, invalid transitions, reopening, and premature closing |
| Routes.test.jsx | 41 | Pagination, search and filters, notifications, load errors, single requests on double click, server starting message, and demo login buttons |
| Shell.test.jsx | 3 | Page layout and phone menu |
| retry.test.js | 3 | Retry rules for failed requests |
| errorMessage.test.js | 4 | Field-by-field error messages |
| client.test.js | 3 | Session kept while the server restarts, ended when it is refused |
| **Total** | **123** | |

Run these commands from the repository root (Java 21, Maven, and installed frontend npm dependencies are required):

```powershell
mvn -f backend/pom.xml test
npm --prefix frontend test -- --maxWorkers=1 --minWorkers=1
```

Backend tests use mocked repositories; frontend tests use jsdom with mocked API responses. They run without Docker or a database. Workflow tests check returned state, audit records, notification recipients, and absence of side effects after rejected changes. This count excludes manual/live API checks and does not imply end-to-end browser coverage or a measured code-coverage percentage.

Portfolio summary: "Verified SmartDesk with 123 automated tests covering validation, access permissions, administrator handover, ticket workflows, notifications, and UI pagination."

## Design decisions

- **PostgreSQL + Flyway, not automatic schema generation:** versioned SQL is reviewable and repeatable; `ddl-auto=validate` detects drift without mutating production. MySQL was not selected—the driver, Flyway module, types, and sequences are PostgreSQL-specific.
- **Short-lived JWT + rotating refresh tokens, not server sessions:** API calls remain stateless while hashed database tokens support logout, rotation, and bulk revocation.
- **Layered authorization, not controller-only checks:** global authentication, `@PreAuthorize`, and service ownership/assignment rules protect both roles and individual records.
- **Explicit workflow transitions, not arbitrary status edits:** actor-specific state rules prevent invalid ticket states, while status and assignment tables preserve audit history.
- **DTOs, not exposed JPA entities:** validation and purpose-built response views avoid mass assignment, lazy-loading serialization, and persistence leakage.
- **Filesystem attachments, not object storage:** this keeps local setup compact, but production needs a persistent disk or an object-store adapter because container filesystems are ephemeral.
- **Modular monolith, not microservices:** one transactional Spring Boot service matches this project's scale without distributed consistency and operational overhead.

## Repository layout

```text
backend/src/main/java/       Spring Boot source
backend/src/main/resources/  application config and Flyway migrations
backend/src/test/java/       backend unit/validation tests
frontend/src/                React source
docker-compose.yml           local full stack
```
