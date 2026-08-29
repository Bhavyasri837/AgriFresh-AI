package com.agrifresh;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AgriFresh AI backend entry point.
 *
 * Phase 1 scope: database foundation and core domain entities only.
 * Authentication (Phase 2), prediction logic (Phase 4), and REST APIs
 * beyond basic CRUD scaffolding are intentionally not implemented yet.
 */
@SpringBootApplication
public class AgriFreshApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgriFreshApplication.class, args);
    }
}
