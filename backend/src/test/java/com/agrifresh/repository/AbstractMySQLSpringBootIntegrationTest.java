package com.agrifresh.repository;

import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;

/**
 * Base class for FULL-APPLICATION-CONTEXT integration tests (i.e. tests annotated
 * with @SpringBootTest, such as controller/auth-flow tests) that need to run
 * against a REAL MySQL 8 instance via Testcontainers, with the actual Flyway
 * migrations applied.
 *
 * WHY THIS CLASS EXISTS SEPARATELY FROM AbstractMySQLIntegrationTest:
 * AbstractMySQLIntegrationTest is annotated with @DataJpaTest, which configures
 * a narrow "repository slice" test context (JPA infra only, no web layer, no
 * security filter chain, no controllers). @DataJpaTest brings in its own
 * DataJpaTestContextBootstrapper. @SpringBootTest brings in its own
 * SpringBootTestContextBootstrapper. Spring's test framework allows only ONE
 * @BootstrapWith-annotated meta-annotation to be active for a given test class
 * (including via inheritance) - having both present (e.g. a @SpringBootTest
 * class extending a @DataJpaTest-annotated base class) fails fast at context
 * bootstrap with:
 *   "found multiple declarations of @BootstrapWith ... SpringBootTestContextBootstrapper /
 *    DataJpaTestContextBootstrapper"
 *
 * Full application-context tests like AuthFlowIT need the real web layer,
 * Spring Security filter chain, and all @Configuration/@Component beans wired
 * up - not the trimmed-down JPA slice - so they must NOT inherit @DataJpaTest.
 * This class provides the same Testcontainers MySQL setup (schema + Flyway
 * migrations against real MySQL) without pulling in @DataJpaTest, so it is
 * safe to combine with @SpringBootTest.
 *
 * SINGLETON CONTAINER PATTERN: same rationale as AbstractMySQLIntegrationTest -
 * the container is started once in a static initializer and never stopped
 * explicitly; Testcontainers' Ryuk reaper cleans it up when the JVM exits. This
 * avoids the "start in beforeAll / stop in afterAll" lifecycle mismatch that
 * would otherwise tear the container down after the first test class using it
 * finishes.
 */
@Tag("requires-docker")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public abstract class AbstractMySQLSpringBootIntegrationTest {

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
        // can assert the seeded crop profiles/users exist.
        registry.add("spring.flyway.locations", () -> "classpath:db/migration,classpath:db/devdata");
    }
}
