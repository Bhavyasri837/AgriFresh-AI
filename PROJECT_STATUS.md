# AgriFresh AI — Project Status

**Last updated:** Phase 1 patch (test-compile fix)
**Current phase:** Phase 1 complete (patched) — awaiting instruction to start Phase 2

---

## Phase 1 patch #3 — Testcontainers/Hikari lifecycle across multiple `*IT.java` classes

**Symptom:** `CropBatchRepositoryIT` passed (2/2), but `CropProfileRepositoryIT`
failed immediately after Testcontainers logged a successfully-started MySQL 8.4
container, with HikariCP reporting:

```
Failed to validate connection
No operations allowed after connection closed.
HikariPool-1 - Connection is not available
Communications link failure
Connection refused
```

**Root cause:** `AbstractMySQLIntegrationTest` declared its MySQL container as
`@Container static final MySQLContainer<?> MYSQL` under a class-level
`@Testcontainers` annotation. That's the correct pattern for a container used by
*one* test class — but this container is shared by *multiple* subclasses
(`CropBatchRepositoryIT`, `CropProfileRepositoryIT`). The JUnit 5 Testcontainers
extension manages a static `@Container` field's lifecycle **per test class**: it
starts the container in that class's `beforeAll` and stops it in that same
class's `afterAll` — regardless of the fact that the field itself is a single
object shared by inheritance. So whichever `*IT.java` subclass finished first
(`CropBatchRepositoryIT`, alphabetically first) stopped the one shared MySQL
container in its `afterAll`. When `CropProfileRepositoryIT` ran next, the
`@Testcontainers` extension tried to reuse (and restart) an already-stopped
container, and Hikari ended up trying to validate/open connections against a
MySQL instance that had just been torn down — hence "communications link
failure" / "connection refused". This is a **documented, known Testcontainers
anti-pattern** (a static `@Container` field shared across multiple test classes
via a common base class), not a bug in Spring, Hikari, or MySQL itself.

**Fix — Testcontainers' own documented "Singleton Container" pattern:**
`backend/src/test/java/com/agrifresh/repository/AbstractMySQLIntegrationTest.java`
no longer manages the container via `@Testcontainers`/`@Container` at all. Instead
the container is started exactly once, in a plain static initializer block, and
`.stop()` is never called:

```diff
- @Testcontainers
  @Tag("requires-docker")
  @DataJpaTest
  @AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
  @Import(JpaAuditingConfig.class)
  public abstract class AbstractMySQLIntegrationTest {

-     @Container
-     static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
-             .withDatabaseName("agrifresh_test")
-             .withUsername("agrifresh_test")
-             .withPassword("agrifresh_test");
+     static final MySQLContainer<?> MYSQL;
+
+     static {
+         MYSQL = new MySQLContainer<>("mysql:8.4")
+                 .withDatabaseName("agrifresh_test")
+                 .withUsername("agrifresh_test")
+                 .withPassword("agrifresh_test");
+         MYSQL.start();
+     }
```

With this pattern the container starts once, for the whole test JVM, the first
time any `*IT.java` subclass loads this base class, and is never stopped mid-run
— Testcontainers' own Ryuk resource-reaper container removes it automatically
when the JVM exits. Every subclass still gets its own, correctly-isolated Spring
`ApplicationContext` (via `@DynamicPropertySource`, which is independent of the
`@Testcontainers` JUnit extension and still resolves the container's current
JDBC URL/username/password fresh per context), but all contexts now point at the
same continuously-running container and port, so there is no restart, no port
change, and no stale Hikari pool between test classes.

This directly satisfies your constraints:
- No H2 substitution, no removal of Testcontainers, no hardcoded port — the port
  is still discovered dynamically via `MYSQL.getJdbcUrl()`.
- No timeouts increased, no sleeps added, no weakened assertions.
- No test skipped or disabled; `@Tag("requires-docker")` is unchanged and only
  gates Docker-less environments.
- The one shared container is available from before any repository test's Spring
  context is created (`static { ... start(); }` runs at class-load time, ahead of
  `@DynamicPropertySource` evaluation and context creation) and stays alive for
  every repository integration test in the suite, exactly as requested.

**Separate finding, addressed as requested — Lombok `@EqualsAndHashCode(of = "id")`
warnings:** confirmed still present and still a real (not cosmetic) issue, not
touched in this patch since it's a distinct concern from the Testcontainers
lifecycle bug and would mean editing all 11 `BaseEntity` subclasses — flagged here
for an explicit decision rather than folded silently into an unrelated fix. To
recap: `id` lives on `BaseEntity`, not on the annotated subclasses themselves, so
Lombok's `of = "id"` whitelist can't find it there ("this field does not exist"),
and the generated `equals()`/`hashCode()` for all 11 `BaseEntity` subclasses end up
comparing no fields at all. No observed test failures from this yet (no entity
collection in the codebase holds more than one instance of the same
`BaseEntity`-derived type), but it's a latent correctness issue worth fixing
deliberately — e.g. moving `@EqualsAndHashCode(of = "id")` onto `BaseEntity`
itself and switching subclasses to `callSuper = true`. Let me know if you'd like
this done as its own follow-up patch.

**Build verification:** this sandbox still has no route to Maven Central
(`repo.maven.apache.org` → 403 via the fixed egress allowlist) and no Docker
installed (same allowlist constraint), so `mvn clean test` / `mvn clean verify`
could not be executed here — confirmed again before writing this up. The fix is
the standard, Testcontainers-documented remedy for a static `@Container` field
shared by inheritance across multiple test classes.

**Please re-run locally with Docker running and report the output:**

```
mvn clean test
mvn clean verify
```

Expected: `CropBatchRepositoryIT` (2 tests) and `CropProfileRepositoryIT`
(3 tests) both pass against the same, single MySQL 8.4 Testcontainers instance,
plus the existing `AgriFreshApplicationTests` H2 smoke test — 6 tests total,
0 failures, 0 errors, 0 skipped, `BUILD SUCCESS` on both `mvn clean test` and
`mvn clean verify`.

---

## Phase 1 patch #2 — JPA auditing not active in Testcontainers repository tests

**Symptom:** `CropBatchRepositoryIT` (and any other `*IT.java` extending
`AbstractMySQLIntegrationTest`) failed on save with:

```
Column 'created_at' cannot be null
```

**Root cause:** `BaseEntity` already correctly declares `@CreatedDate` /
`@LastModifiedDate` with `@EntityListeners(AuditingEntityListener.class)`, and
`JpaAuditingConfig` (`@Configuration` + `@EnableJpaAuditing`) already existed and is
correctly picked up when the full application boots (component-scanned from
`AgriFreshApplication`) — which is why the H2-based `@SpringBootTest` smoke test never
showed this problem.

The Testcontainers repository tests use `@DataJpaTest`, and `@DataJpaTest` is a test
*slice*: by design it loads only JPA/repository infrastructure (entities, repositories,
`DataSource`, Hibernate) and deliberately does **not** component-scan the rest of the
application, including ordinary `@Configuration` classes like `JpaAuditingConfig`. So
`@EnableJpaAuditing` was simply never registered in that slice's `ApplicationContext`,
`AuditingEntityListener` had no auditing handler to delegate to, `createdAt` stayed
`null`, and the insert failed against the real NOT NULL `created_at` column. This is
documented, well-known `@DataJpaTest` behavior (Spring Boot issue #13337 and others),
not a bug in Spring Data JPA.

**Fix:** explicitly import the existing auditing config into the shared Testcontainers
base class, `backend/src/test/java/com/agrifresh/repository/AbstractMySQLIntegrationTest.java`:

```diff
+ import com.agrifresh.config.JpaAuditingConfig;
+ import org.springframework.context.annotation.Import;
  ...
  @Testcontainers
  @Tag("requires-docker")
  @DataJpaTest
  @AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
+ @Import(JpaAuditingConfig.class)
  public abstract class AbstractMySQLIntegrationTest {
```

This is a test-configuration-only change:
- `BaseEntity`'s `@CreatedDate`/`@LastModifiedDate`/`@EntityListeners` are untouched.
- `JpaAuditingConfig` itself is untouched and still the single source of
  `@EnableJpaAuditing` for the whole app — production wiring (the real app boot, via
  `AgriFreshApplication`'s component scan) is unaffected and was never broken.
- No entity, migration, or column nullability changed; `created_at`/`updated_at`
  remain `NOT NULL` in the schema as intended — the fix makes the column populate
  correctly instead of loosening the constraint.
- No test logic changed: `CropBatchRepositoryIT` still asserts
  `saved.getCreatedAt()).isNotNull()` with no manual timestamp-setting added anywhere.
- No tests skipped, disabled, or tagged out — `@Tag("requires-docker")` was already
  present before this patch and only governs whether the Testcontainers tests run in
  environments without Docker; it does not skip them where Docker is available.

**Build verification:** as with the previous patch, this sandbox cannot reach Maven
Central (`repo.maven.apache.org` → 403 via the egress proxy) or run Docker
(`docker` is not installed and cannot be, per the sandbox's fixed network allowlist),
so `mvn clean test` and `mvn clean verify` could not be executed here. The diagnosis and
fix are the standard, documented remedy for this exact `@DataJpaTest` + auditing
interaction. **Please run the following locally and confirm:**

```
mvn clean test              # Surefire: AgriFreshApplicationTests (H2) — should already pass
mvn clean verify            # + Failsafe: CropProfileRepositoryIT, CropBatchRepositoryIT (Testcontainers/MySQL)
```

Expected: all tests pass, including `saved.getCreatedAt()).isNotNull()` in
`CropBatchRepositoryIT`, with Flyway migrations applying cleanly against the real MySQL
container and no tests skipped. If `mvn clean verify` still fails with a *connection*
error to MySQL (as opposed to a null-timestamp/constraint error), that is a separate
issue (e.g. local Docker/Testcontainers environment configuration) — per your instruction
this should be investigated independently rather than assumed to be related to auditing.

---

## Phase 1 patch #1 — test-compile fix

Local `mvn clean test` on a real machine (JDK 21 + Docker) failed during **test
compilation** with:

```
[ERROR] AbstractMySQLIntegrationTest.java:[4,59] cannot find symbol
  class AutoConfigureTestDatabase
```

**Root cause:** a wrong import package, not a missing dependency. The test class
imported `org.springframework.boot.test.autoconfigure.orm.jpa.AutoConfigureTestDatabase`,
but that annotation has always lived in
`org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase` in every
Spring Boot 3.x release (verified against the 3.3.x/3.2.x/3.0.x Javadocs). The
`orm.jpa` package is correct for `@DataJpaTest` (that import was fine) but not for
`@AutoConfigureTestDatabase`. `spring-boot-starter-test` already brings in
`spring-boot-test-autoconfigure`, which contains the class — `pom.xml` needed no change.

**Fix:** one-line import correction in
`backend/src/test/java/com/agrifresh/repository/AbstractMySQLIntegrationTest.java`:

```diff
- import org.springframework.boot.test.autoconfigure.orm.jpa.AutoConfigureTestDatabase;
+ import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
```

No architecture, dependency, or test-strategy changes. The Surefire/Failsafe split,
the Testcontainers-based real-MySQL integration tests, and the `*IT.java` naming
convention are all untouched.

**Build verification:** this sandbox has no network route to Maven Central
(`repo.maven.apache.org` returned `403 Forbidden` through the egress proxy — it isn't
on the allowed domain list), so `mvn clean test` / `mvn clean verify` could not be
executed here even after installing Maven via `apt`. The fix is a verified, doc-confirmed
correction (cross-checked against the Spring Boot 3.0–3.3 API docs for the exact package
of `AutoConfigureTestDatabase`), but **you should re-run `mvn clean test` (and
`mvn clean verify` with Docker running) locally/CI and confirm** before treating this as
closed.

**Separate finding — Lombok `@EqualsAndHashCode(of = "id")` warnings (investigated,
not fixed yet):** every entity that extends `BaseEntity` (`Farm`, `CropProfile`,
`CropBatch`, `BatchImage`, `EnvironmentalReading`, `Prediction`, `QualityScore`,
`Recommendation`, `Intervention`, `Alert`, `User` — 11 classes) declares
`@EqualsAndHashCode(callSuper = false, of = "id")`, but `id` is declared on `BaseEntity`,
not on the annotated class itself. Lombok's `of` whitelist only sees fields declared
directly on the annotated class, so it cannot find `id` there — this is exactly the
"this field does not exist" annotation-processing warning. **This is not harmless**:
because `of` is given but resolves to no valid fields, the generated `equals()`/
`hashCode()` for all 11 classes end up comparing **no fields at all**, meaning e.g. two
different, unsaved `Farm` instances would currently be `.equals()` to each other. It has
no observed effect yet because no entity currently holds a `Set<...>`/`List<...>` of
another `BaseEntity`-derived type (the one collection field in the codebase,
`User.roles`, is a `Set<Role>`, and `Role` does not extend `BaseEntity` — its own `id` is
declared directly on `Role`, so `Role`'s equals/hashCode is correct). `AuditLog` is also
unaffected since it deliberately does not extend `BaseEntity` and declares its own `id`.
Recommended fix (not applied — out of scope for this patch, flagged for confirmation):
move `@EqualsAndHashCode(of = "id")` onto `BaseEntity` itself and switch every subclass
to `@EqualsAndHashCode(callSuper = true)`, or add `@EqualsAndHashCode.Include` directly
via a getter reference. This should be decided on and applied before Phase 2 introduces
JWT/`UserDetails` code that may rely on `User` equality semantics.

---

## Completed phases

- **Phase 0** — Repository inspection and architecture baseline. Repository was empty; no
  existing code. Full inspection report delivered in conversation.
- **Phase 1** — Database, Flyway, core entities and repositories. *(this update)*

## Not yet started

Phases 2–12 (authentication, crop/batch APIs, prediction engine, explainability &
recommendation engine, what-if simulator, frontend, simple/advanced modes, computer
vision & weather, assisted mode/FPO/admin/QR, PWA/offline/security hardening, Docker/deployment).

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
