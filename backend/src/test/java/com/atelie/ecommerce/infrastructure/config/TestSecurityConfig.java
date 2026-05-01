package com.atelie.ecommerce.infrastructure.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/**
 * Configuração de teste para substituir beans problemáticos.
 * Usado em testes @WebMvcTest para evitar carregamento completo do contexto.
 */
@TestConfiguration
public class TestSecurityConfig {

    @Bean
    @Primary
    public MeterRegistry meterRegistry() {
        return new SimpleMeterRegistry();
    }
}
