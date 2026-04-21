package com.atelie.ecommerce.application.service.auth;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class PasswordResetService {

    private final UserRepository userRepository;
    private final CommunicationService communicationService;
    private final PasswordEncoder passwordEncoder;
    private final DynamicConfigService configService;

    public PasswordResetService(UserRepository userRepository,
            CommunicationService communicationService,
            PasswordEncoder passwordEncoder,
            DynamicConfigService configService) {
        this.userRepository = userRepository;
        this.communicationService = communicationService;
        this.passwordEncoder = passwordEncoder;
        this.configService = configService;
    }

    @Transactional
    public void requestReset(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        String token = UUID.randomUUID().toString();
        user.setResetPasswordToken(token);
        user.setResetPasswordExpiresAt(LocalDateTime.now().plusHours(2));
        userRepository.save(user);

        String frontendUrl = configService.requireString("app.frontend-url");
        String resetLink = frontendUrl + "/redefinir-senha?token=" + token;

        try {
            var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forPasswordReset(
                user.getName() != null ? user.getName() : "Usuário", resetLink);
            communicationService.sendAutomation(
                    AutomationType.PASSWORD_RESET,
                    email,
                    emailContext);
        } catch (Exception e) {
            log.warn("Falha ao enfileirar e-mail de recuperação para {}: {}. O token foi salvo.", email, e.getMessage());
        }
    }

    @Transactional
    public void requestAffiliateInvite(String email, String affiliateCode) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        String token = UUID.randomUUID().toString();
        user.setResetPasswordToken(token);
        user.setResetPasswordExpiresAt(LocalDateTime.now().plusHours(48)); // Convite dura mais tempo que reset comum
        userRepository.save(user);

        String frontendUrl = configService.requireString("app.frontend-url");
        String resetLink = frontendUrl + "/redefinir-senha?token=" + token;

        try {
            Map<String, Object> context = new java.util.HashMap<>();
            context.put("name", user.getName() != null ? user.getName() : "Parceiro");
            context.put("reset_link", resetLink);
            context.put("code", affiliateCode);

            communicationService.sendAutomation(
                    AutomationType.AFFILIATE_INVITE,
                    email,
                    context);
        } catch (Exception e) {
            log.warn("Falha ao enfileirar e-mail de convite para {}: {}. O token foi salvo.", email, e.getMessage());
        }
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        User user = userRepository.findByResetPasswordToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Token inválido ou expirado."));

        if (user.getResetPasswordExpiresAt() != null && user.getResetPasswordExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Token expirado.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetPasswordToken(null);
        user.setResetPasswordExpiresAt(null);
        userRepository.save(user);
    }
}
