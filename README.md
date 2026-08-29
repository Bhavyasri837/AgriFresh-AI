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

## Current phase

See `PROJECT_STATUS.md`.
