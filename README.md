# SmartDesk Employee Support

SmartDesk is a full-stack employee support ticket system that allows employees to raise support requests and enables support agents and administrators to manage, assign, track, and resolve them.

## Features

* Role-based access for Employees, Support Agents, and Administrators
* Secure authentication using Spring Security and JWT
* Create, assign, update, and track support tickets
* Ticket comments and attachment support
* Ticket status and assignment history
* User provisioning and account activation
* In-app notifications
* Administrator user management

## Tech Stack

**Frontend**

* React
* Vite
* Material UI
* TanStack Query

**Backend**

* Java 21
* Spring Boot
* Spring Security
* Spring Data JPA
* JWT Authentication

**Database & Tools**

* PostgreSQL
* Flyway
* Docker Compose
* Maven

## Run the Project

### Using Docker

1. Copy `.env.example` to `.env`
2. Set your `JWT_SECRET`
3. Run:

```bash
docker compose up --build
```

Frontend:

```text
http://localhost:5173
```

Swagger API documentation:

```text
http://localhost:8081/swagger-ui/index.html
```

## Run for Development

Start PostgreSQL:

```bash
docker compose up postgres
```

Start the backend:

```bash
cd backend
mvn spring-boot:run
```

Start the frontend:

```bash
cd frontend
npm install
npm run dev
```

## Demo Accounts

For local development, the application includes seeded demo accounts.

| Role          | Email                      |
| ------------- | -------------------------- |
| Employee      | `employee@smartdesk.local` |
| Support Agent | `agent@smartdesk.local`    |
| Administrator | `admin@smartdesk.local`    |

**Demo password:** `SmartDesk@123`

> These credentials are intended only for local development and testing.

## Project Structure

```text
SmartDesk/
├── backend/       Spring Boot backend
├── frontend/      React frontend
├── docker-compose.yml
├── .env.example
└── README.md
```
