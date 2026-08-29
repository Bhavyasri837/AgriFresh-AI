package com.agrifresh;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Fastest possible smoke test: does the Spring context start at all?
 * Uses H2 (see application-test.yml) rather than Testcontainers so it needs no
 * Docker and runs in any environment, including this sandbox... with one caveat:
 * Flyway is disabled here and Hibernate creates the schema directly (ddl-auto:
 * create-drop), so this test does NOT validate the Flyway migrations themselves.
 * That validation is done by the Testcontainers-based repository tests.
 */
@SpringBootTest
@ActiveProfiles("test")
class AgriFreshApplicationTests {

    @Test
    void contextLoads() {
        // If the application context fails to start, this test fails.
    }
}
