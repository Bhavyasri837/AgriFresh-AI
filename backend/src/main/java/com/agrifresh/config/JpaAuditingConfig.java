package com.agrifresh.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Enables automatic population of BaseEntity.createdAt / updatedAt on persist/update. */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
