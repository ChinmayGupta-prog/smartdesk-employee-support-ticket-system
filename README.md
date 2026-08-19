# SmartDesk Employee Support

SmartDesk is a full-stack workplace support ticket system with employee, support-agent, and administrator workflows.

## Stack

- React, Vite, Material UI, TanStack Query
- Java 21, Spring Boot, Spring Security, JWT
- PostgreSQL, Flyway
- Docker Compose

## Run with Docker

1. Copy `.env.example` to `.env` and replace `JWT_SECRET`.
2. Run `docker compose up --build`.
3. Open http://localhost:5173. API docs are at http://localhost:8081/swagger-ui/index.html.

Persistent Docker volumes retain PostgreSQL data and ticket attachments.

## Run for development

Start PostgreSQL with `docker compose up postgres`, then:

```text
cd backend
mvn spring-boot:run
```

In another terminal:

```text
cd frontend
npm install
npm run dev
```

## Development demo accounts

All seeded accounts use password `SmartDesk@123`.

| Role | Email |
|---|---|
| Employee | `employee@smartdesk.local` |
| Support Agent | `agent@smartdesk.local` |
| Administrator | `admin@smartdesk.local` |

These credentials are for local development only.

## Key API routes

- `POST /api/v1/auth/activate`, `/login`, `/refresh`, `/logout`
- Administrators create pending employees and support agents from User Management.
- SmartDesk generates `EMP-{YEAR}-{SEQUENCE}` IDs and shows a one-time activation code once.
- Pending users activate with employee ID, company email, activation code, and a new password.
- `GET/POST /api/v1/tickets`
- `POST /api/v1/tickets/{id}/assign`, `/transition`, `/comments`
- `POST /api/v1/tickets/{id}/attachments`
- `GET /api/v1/categories`, `/notifications`
- Administrator: `GET/POST /api/v1/users`

Access tokens last 15 minutes. Refresh tokens are random, stored only as SHA-256 hashes, rotated on use, and revoked on logout.

## Backend source structure

```text
backend/src/main/java/com/smartdesk/
|-- config/       Spring Security and seed configuration
|-- controller/   REST endpoint controllers
|-- dto/          API request and response models
|-- entity/       JPA entities and domain enums
|-- exception/    Consistent API error responses
|-- repository/   Spring Data JPA repositories
|-- service/      Authentication, tickets, provisioning, and handover logic
`-- SmartDeskApplication.java
```

## Frontend source structure

```text
frontend/src/
|-- api/          Axios client, JWT refresh, and API error handling
|-- auth/         Tab-scoped session and role dashboard helpers
|-- components/   Shared route guard, layout, and notification UI
|-- pages/        Application pages and React Router configuration
`-- main.jsx      React application bootstrap and providers
```

## Verification

```text
cd backend
mvn test

cd ../frontend
npm test
npm run build
```
