package com.atelie.ecommerce.infrastructure.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "com.atelie.ecommerce.infrastructure.persistence")
@EntityScan(basePackages = "com.atelie.ecommerce.infrastructure.persistence")
public class JpaConfig {
}
