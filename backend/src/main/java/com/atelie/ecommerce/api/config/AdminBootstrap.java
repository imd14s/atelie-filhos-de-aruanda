package com.atelie.ecommerce.api.config;

import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * AdminBootstrap
 * Garante que o usuário Admin exista e esteja com a senha sincronizada com o
 * .env.
 * Isso permite rotação de senhas sem tocar no banco de dados manualmente.
 */
@Component
@Slf4j
public class AdminBootstrap implements CommandLineRunner {

    private final JpaUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Obrigatório via env: não há default. Email do único usuário inicial (admin).
     */
    @Value("${ADMIN_EMAIL:}")
    private String adminEmail;

    /** Obrigatório via env: senha do admin. Sem valor default. */
    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    public AdminBootstrap(JpaUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.warn("⚠️ ADMIN_EMAIL e ADMIN_PASSWORD devem ser configurados via variáveis de ambiente. Pulando bootstrap de admin.");
            return;
        }

        userRepository.findByEmail(adminEmail).ifPresentOrElse(
                existingUser -> {
                    // Usuário já existe? Atualiza a senha para garantir sincronia com .env
                    // Só atualiza se o hash for diferente (evita update desnecessário, mas aqui
                    // forçamos por segurança)
                    existingUser.setPassword(passwordEncoder.encode(adminPassword));
                    existingUser.setRole("ADMIN"); // Garante permissão
                    userRepository.save(existingUser);
                    log.info("🔒 Admin User ('{}') atualizado com a senha do ambiente.", adminEmail);
                },
                () -> {
                    // Não existe? Cria novo.
                    UserEntity newAdmin = new UserEntity("Admin Master", adminEmail,
                            passwordEncoder.encode(adminPassword), "ADMIN");

                    // Fallback se o Builder não estiver ativo no Entity
                    if (newAdmin.getName() == null) {
                        newAdmin = new UserEntity("Admin Master", adminEmail, passwordEncoder.encode(adminPassword),
                                "ADMIN");
                    }

                    userRepository.save(newAdmin);
                    log.info("✨ Admin User ('{}') criado com sucesso.", adminEmail);
                });
    }
}
