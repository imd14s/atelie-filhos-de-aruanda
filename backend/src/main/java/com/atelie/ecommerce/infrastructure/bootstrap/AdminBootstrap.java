package com.atelie.ecommerce.infrastructure.bootstrap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.auth.UserApplicationService;

/**
 * AdminBootstrap
 * Garante que o usuário Admin exista e esteja com a senha sincronizada com o .env.
 * Movido para a camada de infraestrutura para isolar da API (CP-1.4).
 * Agora depende do Porto de Domínio (UserRepository) em vez da implementação JPA.
 * 
 * Execution Order: 2 (after DataSeeder which runs at default order 0)
 * This ensures AdminBootstrap runs AFTER DataSeeder, so the correct password
 * from .env is applied after DataSeeder potentially resets user passwords.
 */
@Component
@Order(2)
@Slf4j
@RequiredArgsConstructor
public class AdminBootstrap implements CommandLineRunner {

    private final UserApplicationService userApplicationService;

    @Value("${ADMIN_EMAIL}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.warn("⚠️ ADMIN_EMAIL e ADMIN_PASSWORD não configurados. Pulando bootstrap de admin.");
            return;
        }

        userApplicationService.syncAdminUser(adminEmail, adminPassword);
    }
}
