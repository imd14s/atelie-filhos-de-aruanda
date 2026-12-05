package com.atelie.ecommerce;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Classe principal da aplicação. Responsável apenas por iniciar o Spring Boot.
 */
@SpringBootApplication
@EnableScheduling
public class EcommerceApplication {

	/**
	 * Fixa o fuso padrão da JVM antes de qualquer bean ser criado.
	 *
	 * <p>
	 * O fuso precisa ser definido no carregamento da classe, e não em um
	 * {@code @PostConstruct}: a camada de persistência captura o fuso padrão durante a
	 * inicialização e, quando a JVM sobe em UTC (como nas esteiras de integração), as
	 * datas sem horário (vendas e despesas) passam a ser lidas um dia antes. O
	 * container de produção já sobe com {@code TZ=America/Sao_Paulo}; esta fixação
	 * garante o mesmo comportamento em qualquer ambiente.
	 * </p>
	 */
	static {
		TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"));
	}

	/**
	 * Ponto de entrada da aplicação.
	 *
	 * @param args argumentos de linha de comando
	 */
	public static void main(String[] args) {
		SpringApplication.run(EcommerceApplication.class, args);
	}
}
