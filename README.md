# AgriFresh AI

**Predict. Prevent. Preserve. Profit.**

AI-based perishable goods spoilage prediction and decision-support platform for farmers.
See `PROJECT_STATUS.md` for current build status, what's implemented, and what's next.

## Repository layout

```
agrifresh-ai/
├── backend/           Spring Boot 3 backend (Java 21, MySQL 8, Flyway)
├── frontend/           (not yet created - Phase 7)
├── docker-compose.yml  Local MySQL for development
├── PROJECT_STATUS.md   Living status doc - read this first
└── README.md           This file
```

## Quick start (backend, local development)

Requirements: JDK 21, Maven 3.9+, Docker (for local MySQL and for the
Testcontainers-based integration tests).

```bash
# 1. Start a local MySQL instance
cp backend/.env.example backend/.env   # then edit backend/.env with real local values
docker compose up -d

# 2. Export the same variables (or use a tool like direnv) so Spring Boot can read them
export $(grep -v '^#' backend/.env | xargs)

# 3. Build and run unit tests (fast, no Docker needed beyond step 1)
cd backend
mvn clean test

# 4. Run the full verification, including Testcontainers-based repository
#    integration tests against a real MySQL 8 container (requires Docker)
mvn clean verify

# 5. Run the application
mvn spring-boot:run
```

The application will apply all Flyway migrations (and, in the `dev` profile,
seed the six initial crop profiles) automatically on startup.

## Authentication API (Phase 2)

Stateless JWT authentication with phone-number-first identification and BCrypt password security.

### Endpoints

| Method | Endpoint | Description | Access |
|---|---|---|---|
| `POST` | `/api/auth/register` | Register a new farmer account | Public |
| `POST` | `/api/auth/login` | Authenticate with phone & password | Public |
| `GET` | `/api/auth/me` | Fetch authenticated user profile | Protected (JWT) |

### Request/Response Formats

#### Register (`POST /api/auth/register`)
```json
{
  "fullName": "Suraj Patel",
  "phoneNumber": "9876543210",
  "email": "suraj@agrifresh.com",
  "password": "securePassword123",
  "preferredLanguage": "hi"
}
```
*Note: Public registration strictly creates accounts with the `FARMER` role. Server-side logic ignores any client-supplied role parameters.*

#### Login (`POST /api/auth/login`)
```json
{
  "phoneNumber": "9876543210",
  "password": "securePassword123"
}
```

#### Auth Response (`POST /api/auth/register`, `POST /api/auth/login`)
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "userId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "fullName": "Suraj Patel",
  "phoneNumber": "+919876543210",
  "email": "suraj@agrifresh.com",
  "roles": ["FARMER"],
  "preferredLanguage": "hi"
}
```

#### Current User (`GET /api/auth/me`)
Headers: `Authorization: Bearer <accessToken>`
```json
{
  "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "fullName": "Suraj Patel",
  "phoneNumber": "+919876543210",
  "email": "suraj@agrifresh.com",
  "preferredLanguage": "hi",
  "roles": ["FARMER"]
}
```

## Current phase

See `PROJECT_STATUS.md`.

# Goods-Spoilage-Prediction
