package com.agrifresh.repository;

import com.agrifresh.config.JpaAuditingConfig;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;

/**
 * Base class for repository tests that run against a REAL MySQL 8 instance (via
 * Testcontainers) with the actual Flyway migrations applied - both db/migration
 * and db/devdata, so the seed data is exercised too. This is the test that
 * genuinely validates the Flyway migrations and entity mappings against MySQL,
 * not just against H2's MySQL-compatibility mode.
 *
 * REQUIRES DOCKER. These tests are tagged "requires-docker" and will not run in
 * environments without a Docker daemon (such as the sandbox this project was
 * scaffolded in) - they are intended to run locally and in CI, where Docker is
 * available.
 *
 * NOTE ON JPA AUDITING: @DataJpaTest deliberately loads only JPA/repository
 * infrastructure - it does NOT pick up regular @Configuration classes from the
 * main application (that's by design, to keep the slice fast and narrow). Since
 * JpaAuditingConfig (which carries @EnableJpaAuditing) lives outside this slice's
 * auto-detected component set, it must be imported explicitly, or
 * BaseEntity.createdAt/updatedAt silently stay null in these tests even though
 * auditing works correctly in the full application and in @SpringBootTest-based
 * tests. This does not change production wiring: JpaAuditingConfig is still
 * picked up normally via component scan when the application boots for real.
 *
 * SINGLETON CONTAINER PATTERN - why there's no @Testcontainers/@Container here:
 * This base class is extended by MULTIPLE test classes (CropProfileRepositoryIT,
 * CropBatchRepositoryIT, ...). The JUnit 5 Testcontainers extension (@Testcontainers)
 * manages a static @Container field's lifecycle per TEST CLASS: it starts the
 * container in that class's beforeAll and - critically - stops it in that same
 * class's afterAll, even though the field itself is a single shared static
 * instance inherited from this base class. So the first subclass to finish its
 * tests would stop the one and only MySQL container, and every subsequent
 * subclass would then try to reuse a dead container: Hikari would hold (or try
 * to open) connections to a MySQL instance that Testcontainers had already torn
 * down, producing exactly "Communications link failure" / "Connection refused" /
 * "No operations allowed after connection closed" - not a real bug in Hikari or
 * Spring, but a lifecycle mismatch between a per-class-scoped extension and a
 * container meant to be shared across the whole suite.
 *
 * The fix is Testcontainers' own documented "singleton container" pattern: start
 * the container exactly once, in a static initializer, with no @Container/
 * @Testcontainers lifecycle management at all, and never call stop() explicitly.
 * The container then stays up for the entire JVM/test-run lifetime and is shared
 * by every subclass; Testcontainers' Ryuk resource-reaper container removes it
 * automatically when the JVM exits. Each subclass still gets its own Spring
 * ApplicationContext (via @DynamicPropertySource, evaluated fresh per context),
 * but all of those contexts point at the same, continuously-running MySQL
 * container and port - so there's no restart, no port change, and no stale
 * Hikari pool.
 */
@Tag("requires-docker")
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
public abstract class AbstractMySQLIntegrationTest {

    static final MySQLContainer<?> MYSQL;

    static {
        MYSQL = new MySQLContainer<>("mysql:8.4")
                .withDatabaseName("agrifresh_test")
                .withUsername("agrifresh_test")
                .withPassword("agrifresh_test");
        MYSQL.start();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        // Apply both the core schema migrations AND the dev seed data, so tests
        // can assert the seeded crop profiles exist.
        registry.add("spring.flyway.locations", () -> "classpath:db/migration,classpath:db/devdata");
    }
}
