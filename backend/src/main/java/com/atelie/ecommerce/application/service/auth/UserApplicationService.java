package com.atelie.ecommerce.application.service.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Serviço de Aplicação para Gestão de Usuários.
 * Isola a lógica de orquestração de usuários da infraestrutura e da API (CP-1.4).
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class UserApplicationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Sincroniza ou cria o usuário administrador inicial do sistema.
     * Utilizado principalmente durante o bootstrap da aplicação.
     */
    @Transactional
    public void syncAdminUser(String email, String password) {
        userRepository.findByEmail(email).ifPresentOrElse(
            existingUser -> {
                existingUser.setPassword(passwordEncoder.encode(password));
                existingUser.setRole(Role.ADMIN);
                userRepository.save(existingUser);
                log.info("🔒 Usuário Admin ('{}') sincronizado via UserApplicationService.", email);
            },
            () -> {
                User firstAdmin = User.builder()
                        .name("Administrator")
                        .email(email)
                        .password(passwordEncoder.encode(password))
                        .role(Role.ADMIN)
                        .emailVerified(true)
                        .active(true)
                        .build();

                userRepository.save(firstAdmin);
                log.info("🚀 Primeiro Usuário Admin ('{}') criado via UserApplicationService.", email);
            }
        );
    }
}
