package com.atelie.ecommerce.infrastructure.http;

import java.time.Duration;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * Configuração do {@link RestTemplate} compartilhado pelas integrações externas.
 *
 * <p>
 * O cliente HTTP do JDK é fixado explicitamente: a biblioteca de NF-e traz o
 * Apache HttpClient 5 para o classpath e, sem essa fixação, o Spring trocaria
 * silenciosamente o cliente de todas as integrações existentes.
 * </p>
 */
@Configuration
public class RestTemplateConfig {

	/**
	 * Cria o RestTemplate com timeouts de conexão e leitura.
	 *
	 * @param builder builder do Spring Boot
	 * @return RestTemplate configurado
	 */
	@Bean
	public RestTemplate restTemplate(RestTemplateBuilder builder) {
		return builder.requestFactory(SimpleClientHttpRequestFactory::new).setConnectTimeout(Duration.ofSeconds(5)) // 5s para conectar
				.setReadTimeout(Duration.ofSeconds(10)) // 10s para receber dados
				.build();
	}
}
