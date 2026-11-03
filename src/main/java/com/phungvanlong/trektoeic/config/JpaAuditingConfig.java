package com.phungvanlong.trektoeic.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Enable JPA Auditing for createdAt/updatedAt and asynchronous task execution (email sending).
 */
@Configuration
@EnableJpaAuditing
@EnableAsync
public class JpaAuditingConfig {
}

