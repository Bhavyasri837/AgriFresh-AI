# AgriFresh AI — Project Status

**Last updated:** Phase 3 (Crop Profile, Farm, Crop Batch, Batch Image & Environmental Reading APIs)
**Current phase:** Phase 1 — COMPLETE, Phase 2 — COMPLETE, Phase 3 — implemented, awaiting local build verification

---

## Phase 3 — Core Domain APIs (implemented, unverified in this sandbox — see note below)

Full CRUD REST API surface for farms, crop batches, batch image metadata, and
environmental readings, plus read-only crop profile lookups — all built on the
Phase 1 entities/Flyway schema and the Phase 2 JWT security pipeline. **No schema
changes were needed**; every table Phase 3 needed already existed from `V1`–`V6`.

### Implementation summary
- **Files created:**
  - `security/OwnershipGuard.java` — single enforcement point used by every Phase 3
    service: throws `AccessDeniedException` (→ 403, via the existing
    `GlobalExceptionHandler`) unless the caller owns the resource or holds
    `ROLE_ADMIN`.
  - `dto/FarmRequest.java`, `dto/FarmResponse.java`, `dto/CropBatchRequest.java`,
    `dto/CropBatchResponse.java`, `dto/BatchImageRequest.java`,
    `dto/BatchImageResponse.java`, `dto/EnvironmentalReadingRequest.java`,
    `dto/EnvironmentalReadingResponse.java`, `dto/CropProfileResponse.java`
  - `service/FarmService.java` + `FarmServiceImpl.java`
  - `service/CropBatchService.java` + `CropBatchServiceImpl.java`
  - `service/BatchImageService.java` + `BatchImageServiceImpl.java`
  - `service/EnvironmentalReadingService.java` + `EnvironmentalReadingServiceImpl.java`
  - `service/CropProfileService.java` + `CropProfileServiceImpl.java` (read-only)
  - `controller/FarmController.java`, `controller/CropBatchController.java`,
    `controller/BatchImageController.java`,
    `controller/EnvironmentalReadingController.java`,
    `controller/CropProfileController.java`
  - `test/controller/AbstractApiIntegrationTest.java` (shared MockMvc + Testcontainers
    base + `registerFarmer()` helper for the new controller ITs)
  - `test/controller/FarmControllerIT.java`, `test/controller/CropBatchControllerIT.java`,
    `test/controller/BatchImageControllerIT.java`,
    `test/controller/EnvironmentalReadingControllerIT.java`,
    `test/controller/CropProfileControllerIT.java`
  - `docs/PHASE_3_API.md` — full endpoint reference, request/response shapes,
    validation rules, error format, and a curl walkthrough.
- **Files modified:**
  - `repository/CropBatchRepository.java` — added `existsByBatchCode` and
    `findByFarm_Owner_Id` (ownership-scoped "my batches" listing).
  - `dto/package-info.java`, `service/package-info.java`,
    `controller/package-info.java` — updated from "intentionally empty" now that
    Phase 3 populated them.
  - `PROJECT_STATUS.md` (this file).

### Ownership enforcement (the core Phase 3 security requirement)
Every Farm/CropBatch/BatchImage/EnvironmentalReading resolves its owning `User`
(directly for `Farm`, transitively via `farm → owner` for everything else) and
every read/write service method calls `OwnershipGuard.checkOwnerOrAdmin(...)`
before touching the resource — not just on create. Consequences:
- Farmer B reading, updating, or deleting Farmer A's farm/batch/image/reading by
  UUID → **403 Forbidden**.
- Farmer A cannot re-assign one of their own batches onto a farm Farmer B owns
  (checked explicitly in `CropBatchServiceImpl.updateCropBatch`) — closes the
  "move it onto someone else's farm" edge case, not just "read someone else's
  farm."
- `ROLE_ADMIN` is a deliberate bypass (mirrors the existing `/api/admin/**` role
  gate), so support/admin staff can still investigate any farmer's data.
- Resource genuinely absent vs. present-but-not-yours are distinguished (`404`
  vs `403`) using the same `ResourceNotFoundException`/`AccessDeniedException`
  pattern `GlobalExceptionHandler` already had from Phase 2 — no exception
  handling changes were needed.

### Crop batch codes
`batchCode` is optional on create. If omitted, the server generates a unique,
human-friendly code (`AF-<crop prefix>-<year>-<random 6-char suffix>`, matching
the format documented on the `CropBatch` entity) rather than requiring a
sequential-counter table — no schema change, no race-condition-prone shared
counter, checked-and-retried against `existsByBatchCode` on the rare collision.

### What was deliberately NOT done (per phase scope)
- No Phase 4 prediction/ML logic — `Prediction`/`QualityScore` remain unpopulated.
- No React frontend.
- No IoT/sensor hardware integration (`ReadingSource.SENSOR` stays reserved/unused).
- No actual image file upload/storage — `BatchImage` only tracks a path/URL string
  and capture time, per its existing Phase 1 entity-level documentation.
- No `SecurityConfig` changes — the existing `.anyRequest().authenticated()` rule
  already covers every new endpoint; only `CropProfile` reads are intentionally
  ownership-free (shared reference data), which required no special-casing since
  it's simply not gated by `OwnershipGuard`.

---

## ⚠️ Build verification — could not be executed in this environment (same limitation as Phase 1/2)

**This sandbox still has no Docker daemon and no network route to Maven Central**
(confirmed again for Phase 3 — `mvn` resolution fails the same way it did for the
Phase 2 AuthFlowIT fixes). I could not run `mvn clean test` or `mvn clean verify`
here.

What I did instead to catch errors without a compiler:
- Read every existing entity, repository, DTO, and security class involved
  **before** writing any Phase 3 code, and cross-checked every field/method name
  used in the new services/controllers/tests against the actual source (not
  assumed) — e.g. `Farm.getOwner()`, `CropBatch.getFarm()`, `CustomUserDetails.getId()`,
  `CropProfileRepository.findByCropKey()`, `AuthResponse.accessToken`/`userId`,
  the exact JSON field names the register/login endpoints already return.
- Ran a brace-balance and package-declaration-vs-directory consistency check
  across every new/modified file — no issues found.
- Ran a check that every `com.agrifresh.*` import in every new file resolves to
  an actual file in the repository — no issues found.
- Verified `GlobalExceptionHandler` already handles every exception type the new
  services throw (`ResourceNotFoundException` → 404, `AccessDeniedException` →
  403, `DuplicateResourceException` → 409, `MethodArgumentNotValidException` →
  400) without modification.
- Verified no new dependency is required — `spring-boot-starter-test` (already
  present) covers JUnit 5/AssertJ/Hamcrest/MockMvc, and `spring-boot-starter-validation`
  (already present) covers the `@Valid`/Jakarta Bean Validation annotations used
  on every new DTO.

**What you need to do:** run `mvn clean test` then (with Docker running)
`mvn clean verify` locally/CI and send me the output. Expected: existing 12
unit/application tests + `AuthFlowIT` (14) + `CropBatchRepositoryIT` (2) +
`CropProfileRepositoryIT` (3) all still pass unchanged, plus the new Phase 3
integration tests (`FarmControllerIT`, `CropBatchControllerIT`,
`BatchImageControllerIT`, `EnvironmentalReadingControllerIT`,
`CropProfileControllerIT` — 18 new test methods across those 5 classes,
several of which specifically assert cross-farmer 403s). If anything fails to
compile or a test fails, send me the exact error and I'll fix it — I'd rather
know now than have it surface in Phase 4.

---

## Completed phases

- **Phase 0** — Repository inspection and architecture baseline.
- **Phase 1** — Database, Flyway, core entities and repositories.
- **Phase 2** — Authentication, JWT, role authorization, DTOs, security pipeline, unit & integration tests.
- **Phase 3** — Crop Profile, Farm, Crop Batch, Batch Image, and Environmental Reading APIs with per-farmer ownership enforcement (implemented; build unverified in this sandbox, see above).

## Next phase

- **Phase 4** — Prediction/ML engine (explicitly not started; out of scope for Phase 3).

---

## Phase 2 — Authentication & Authorization (COMPLETE)

Full working authentication and authorization system using Spring Security 6, JJWT 0.12.6, and BCrypt.

### Implementation Summary
- **Dependencies added:** `spring-boot-starter-security`, `jjwt-api:0.12.6`, `jjwt-impl:0.12.6`, `jjwt-jackson:0.12.6`, `spring-security-test`.
- **Files Created:**
  - `dto/RegisterRequest.java`, `dto/LoginRequest.java`, `dto/AuthResponse.java`, `dto/CurrentUserResponse.java`, `dto/ErrorResponse.java`
  - `security/JwtProperties.java`, `security/JwtTokenProvider.java`, `security/CustomUserDetails.java`, `security/CustomUserDetailsService.java`
  - `security/JwtAuthenticationFilter.java`, `security/JwtAuthenticationEntryPoint.java`, `security/CustomAccessDeniedHandler.java`, `security/SecurityConfig.java`
  - `service/PhoneUtils.java`, `service/AuthService.java`, `service/AuthServiceImpl.java`
  - `controller/AuthController.java`
  - `exception/GlobalExceptionHandler.java`, `exception/DuplicateResourceException.java`, `exception/InvalidCredentialsException.java`, `exception/ResourceNotFoundException.java`
  - `test/security/JwtTokenProviderTest.java`, `test/service/PhoneUtilsTest.java`, `test/service/AuthServiceUnitTest.java`, `test/controller/AuthFlowIT.java`
- **Files Modified:**
  - `backend/pom.xml`
  - `backend/src/main/resources/application.yml`
  - `backend/src/main/java/com/agrifresh/entity/BaseEntity.java`
  - `backend/src/main/java/com/agrifresh/entity/User.java`
  - `backend/.env.example`
  - `README.md`
  - `PROJECT_STATUS.md`

### Authentication Flow & Security Protections
1. **Farmer-First Primary Identifier:** Phone number is the primary login identifier (`phoneNumber`). Normalization via `PhoneUtils` handles Indian formats (`+919876543210`, `9876543210`, `09876543210`).
2. **Role Security:** Public registration (`POST /api/auth/register`) strictly assigns the `FARMER` role. Any client payload attempting to specify `ADMIN`, `AGRICULTURAL_OFFICER`, or `FPO_MANAGER` is ignored/overridden by server logic.
3. **Stateless JWT Security:** JWT contains `sub` (user UUID), `phoneNumber`, `fullName`, `roles`, `iat`, `exp`. Keys signed using HMAC-SHA256 with minimum 256-bit key length.
4. **Data Confidentiality:** DTOs guarantee `password` and `passwordHash` are never returned in responses or exposed in exceptions/logs.
5. **Standard Error Responses:** Generic "Invalid credentials" error messages for login failures to prevent user enumeration.

---

## What was implemented in Phase 1

### Backend project foundation
- Maven project (`backend/pom.xml`): Spring Boot 3.3.4, Java 21, Spring Web, Spring Data
  JPA, Spring Validation, Spring Actuator, MySQL Connector/J, Flyway (+ flyway-mysql),
  Lombok, plus test dependencies (Spring Boot Test, H2, Testcontainers JUnit5 + MySQL).
- Full package structure created exactly per the architecture spec: `config`,
  `controller`, `dto`, `entity` (+ `entity.enums`), `repository`, `service`, `exception`,
  `prediction`, `recommendation`, `weather`, `vision`, `notification`, `storage`, `audit`,
  `security`. Packages not yet populated (everything except `entity`, `repository`,
  `config`) contain a documented `package-info.java` stating which phase will populate
  them — no fake/stub classes.

### Domain model (JPA entities)
12 entities as specified, all extending a shared `BaseEntity` (UUID primary key,
`createdAt`/`updatedAt` via Spring Data JPA auditing) except `Role` (small fixed set,
`Long` id) and `AuditLog` (deliberately append-only, no `updatedAt`):

`User`, `Role`, `Farm`, `CropProfile`, `CropBatch`, `BatchImage`,
`EnvironmentalReading`, `Prediction`, `QualityScore`, `Recommendation`,
`Intervention`, `Alert`, `AuditLog`.

Plus 12 supporting enums (`SensitivityLevel`, `QuantityUnit`, `MaturityStage`,
`StorageType`, `PackagingType`, `BatchStatus`, `ReadingSource`, `RiskLevel`,
`QualityTrend`, `RecommendationCategory`, `RecommendationPriority`, `AlertSeverity`).

Key modeling decisions:
- `User.passwordHash` exists but is nullable — no auth logic in Phase 1 (Phase 2).
- `CropProfile` stores full future-prediction configuration (temp/humidity ranges,
  sensitivities, quality-life range, storage/transport guidance text, risk thresholds)
  but **no calculation logic** — that's Phase 4/5.
  `Prediction` and `QualityScore` are pure data holders for the same reason; `engineVersion`
  on `Prediction` exists so future rows can be traced to a transparent rule-based engine
  and never mislabeled as a trained ML model.
- `Recommendation.category`/`priority` map directly to the structured, rule-driven
  categories in the spec — the entity exists but the engine that populates it is Phase 5.
- No physical sensors required: `EnvironmentalReading.source` includes `SENSOR` only as a
  future-reserved option; `MANUAL` and `WEATHER_API` are the values actually used.

### Repositories
One Spring Data JPA repository per entity, each with a couple of targeted derived-query
finder methods (e.g. `CropBatchRepository.findByBatchCode`, `findByStatus`;
`CropProfileRepository.findByCropKey`, `findByActiveTrue`). No service or controller
layer yet — that begins in Phase 2/3.

### Database (MySQL 8, Flyway-owned schema)
Six migrations under `db/migration/` (always applied, every environment):

| Migration | Tables created |
|---|---|
| `V1__create_users_and_roles.sql` | `roles`, `users`, `user_roles` (+ seeds the 4 fixed roles) |
| `V2__create_farms_and_crop_profiles.sql` | `farms`, `crop_profiles` |
| `V3__create_crop_batches.sql` | `crop_batches`, `batch_images` |
| `V4__create_predictions_and_quality.sql` | `environmental_readings`, `predictions`, `quality_scores` |
| `V5__create_recommendations_and_interventions.sql` | `recommendations`, `interventions` |
| `V6__create_alerts_and_audit.sql` | `alerts`, `audit_logs` |

Plus one migration under `db/devdata/` (`V7__seed_crop_profiles_dev.sql`), applied **only**
in the `dev` Spring profile via a separate Flyway `locations` entry — never in `prod`.
Seeds all 6 initial crop profiles (Tomato, Mango, Banana, Chilli, Brinjal, Leafy
Vegetables) with clearly-marked `[DEV SEED]` placeholder guidance text.

All tables use `BINARY(16)` UUID primary keys (except `roles`, which uses `BIGINT
AUTO_INCREMENT` since it's a small fixed set), proper foreign keys, indexes on FK/lookup
columns, `DECIMAL` types for all measurements (never `FLOAT`/`DOUBLE`), and `CHECK`
constraints restricting enum-backed columns to their valid values.

Hibernate is configured with `ddl-auto: validate` — it can confirm entity mappings match
the Flyway-created schema but will never itself generate or alter DDL. Flyway is the
single source of truth for schema.

### Configuration
- `application.yml` (common, env-var driven — no hardcoded credentials anywhere)
- `application-dev.yml` (adds the dev seed-data Flyway location, verbose SQL logging)
- `application-prod.yml` (schema-only Flyway locations, SSL enabled by default, quieter
  logging)
- `.env.example` documenting every required/optional environment variable, with
  placeholders reserved for Phase 2 (`JWT_SECRET`) and Phase 9 (`WEATHER_API_KEY`) —
  commented out since unused yet
- Root `docker-compose.yml`: local MySQL 8.4 only. The Spring Boot app itself is not
  containerized yet (Phase 12).
- `.gitignore` covering `.env`, build output, and future frontend `node_modules`/`dist`.

### Tests
- `AgriFreshApplicationTests` — Spring context load smoke test, H2 in-memory DB
  (`spring.jpa.hibernate.ddl-auto=create-drop`, Flyway disabled). Fast, needs no Docker,
  but does **not** validate the Flyway migrations themselves.
- `AbstractMySQLIntegrationTest` — shared Testcontainers base class that spins up a real
  MySQL 8.4 container and applies the actual Flyway migrations (`db/migration` +
  `db/devdata`), so these tests are the real validation of migrations + entity mappings
  against MySQL.
  - `CropProfileRepositoryIT` — asserts all 6 seeded crop profiles exist with expected
    values; persists/retrieves a new profile.
  - `CropBatchRepositoryIT` — persists a full `User` → `Farm` → `CropBatch` (with
    `CropProfile` reference) graph and reloads it; asserts the `batch_code` uniqueness
    constraint is enforced.
  - These are named `*IT.java` (not `*Test.java`) so Maven Surefire's default `mvn test`
    does **not** run them (no Docker needed for a plain `mvn test`); Maven Failsafe
    (`mvn verify`) runs them and requires a local Docker daemon.

---

## ⚠️ Build verification — could not be executed in this environment

This is important and I want to be direct about it rather than claim a false pass:

**The sandbox this project was scaffolded in has no Maven installed, no Docker, and no
network access to a dependency repository.** I was not able to run `mvn compile`,
`mvn test`, or `mvn verify` here, and therefore cannot claim the project actually builds
or that the Flyway migrations actually apply cleanly against real MySQL.

What I *did* do to catch errors without a compiler:
- Manually authored every file against known-correct Spring Boot 3.3 / Jakarta
  Persistence 3 / Flyway 10 APIs.
- Ran an automated brace/parenthesis-balance and package-declaration-vs-directory
  consistency check across all 57 `.java` files — no issues found.
- Cross-checked every entity's `@Column`/`@JoinColumn` name against the corresponding
  Flyway migration's column definitions, table by table — no missing/mismatched columns
  (two regex false-positives from a join-table artifact and a CHECK-constraint parsing
  quirk, both verified benign by hand).
- Cross-checked every `@Enumerated` Java enum's constant list against the corresponding
  migration `CHECK` constraint list — all match exactly.

**What you need to do:** after downloading the project, run `mvn clean verify` (with
Docker running, for the Testcontainers integration tests) or at minimum `mvn clean test`
(no Docker needed) on your machine or CI, and let me know the result. If anything fails
to compile or a test fails, send me the error output and I'll fix it before we consider
Phase 1 truly done — I'd rather find that out now than have you discover it three phases
later.

---

## Database status
Schema fully defined via Flyway (`V1`–`V6`), dev seed data via `V7` (dev-only location).
Not yet verified against a real MySQL instance (see above).

## API status
No REST endpoints exist yet. Deliberately out of scope for Phase 1 per the phase spec.

## Frontend status
Not started. `frontend/` directory does not exist yet (Phase 7).

## Tests
7 test classes / cases written (1 context-load smoke test + 5 integration test methods
across 2 `*IT.java` classes). Not yet executed against a live environment (see build
verification note above).

## Known limitations
- Build/test execution unverified in this environment — must be verified locally/CI
  before trusting Phase 1 as "done" in the strict sense.
- No authentication yet — anyone with direct repository access could read/write any
  entity if a controller layer existed (it doesn't yet).
- No service or controller layer at all yet.
- Seed data values (temperature/humidity ranges, quality-life days, risk thresholds) are
  reasonable development placeholders, not sourced from validated agronomic data —
  clearly marked `[DEV SEED]` in the migration and excluded from `prod`.

## Important architectural decisions
- **Flyway locations split by profile** (`db/migration` vs `db/devdata`) to keep seed
  data out of production without a manual "delete before deploying" step.
- **`ddl-auto: validate`** everywhere — Flyway is the only thing that ever touches schema.
- **UUID (`BINARY(16)`) primary keys** for all growing/user-data tables; `roles` uses a
  simple auto-increment `BIGINT` since it's a small, fixed, rarely-changing set.
- **`AuditLog` does not extend `BaseEntity`** — audit rows are immutable/append-only, so
  it has no `updatedAt`.
- **Failsafe vs. Surefire split** for tests — `*IT.java` naming keeps Docker-dependent
  Testcontainers tests out of the fast default `mvn test` loop while still making them
  easy to run via `mvn verify`.

## Next phase
**Phase 2 — Authentication, JWT and roles.** Not started; awaiting explicit instruction.
