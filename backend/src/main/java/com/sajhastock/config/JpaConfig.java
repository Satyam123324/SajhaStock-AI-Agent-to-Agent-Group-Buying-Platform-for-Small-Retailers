package com.sajhastock.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables @CreatedDate / @LastModifiedDate auditing on entities.
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
