package com.atelie.ecommerce;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
/**
 * Classe principal da aplicação.
 * Responsável apenas por iniciar o Spring Boot.
 */
@SpringBootApplication
@EnableScheduling
public class EcommerceApplication {

    public static void mainMethod(String[] args) {
        SpringApplication.run(EcommerceApplication.class, args);
    }

    @jakarta.annotation.PostConstruct
    public void initializeTimeZone() {
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/Sao_Paulo"));
    }

}
