package com.atelie.ecommerce.infrastructure.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configura o bean Clock com fuso horario de Brasilia (America/Sao_Paulo).
 * Usado para gerar timestamps consistentes em toda a aplicacao.
 * Retorna o horario atual no fuso America/Sao_Paulo.
 */
@Configuration
public class ClockConfig {

	static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

	@Bean
	public Clock systemClock() {
		return Clock.system(BRASILIA);
	}
}
