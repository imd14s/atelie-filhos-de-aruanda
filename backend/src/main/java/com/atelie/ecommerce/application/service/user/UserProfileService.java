package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.user.dto.ChangePasswordRequest;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CommunicationService communicationService;

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException("A nova senha e a confirmação não coincidem.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BusinessException("A senha atual está incorreta.");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Disparar e-mail de notificação
        communicationService.sendAutomation(
                AutomationType.PASSWORD_CHANGE,
                user.getEmail(),
                Map.of("name", user.getName())
        );
    }

    @Transactional
    public void updateProfile(UUID userId, com.atelie.ecommerce.api.user.dto.UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        if (request.getName() != null) {
            user.setName(request.getName());
        }
        // Removed setPhone as requested
        if (request.getCellphone() != null) {
            user.setCellphone(request.getCellphone());
        }
        if (request.getDocument() != null) {
            user.setDocument(request.getDocument());
        }
        if (request.getDocumentType() != null) {
            user.setDocumentType(request.getDocumentType());
        }
        if (request.getBirthDate() != null) {
            user.setBirthDate(request.getBirthDate());
        }
        if (request.getGender() != null) {
            user.setGender(request.getGender());
        }

        userRepository.save(user);
    }

    @Transactional
    public void updateProfileIfMissing(UUID userId, String document, String documentType, String cellphone) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        boolean updated = false;

        org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(UserProfileService.class);
        logger.info("[PROFILE-SYNC] Verificando dados faltantes para usuario: {}. Doc: {}, Type: {}, Phone: {}", 
                userId, document, documentType, cellphone);

        if ((user.getDocument() == null || user.getDocument().isBlank()) && document != null && !document.isBlank()) {
            logger.info("[PROFILE-SYNC] Atualizando documento: {} -> {}", user.getDocument(), document);
            user.setDocument(document);
            updated = true;
        }

        if (documentType != null && !documentType.isBlank() && (user.getDocumentType() == null || user.getDocumentType().isBlank())) {
            logger.info("[PROFILE-SYNC] Atualizando tipo documento: {} -> {}", user.getDocumentType(), documentType);
            user.setDocumentType(documentType);
            updated = true;
        }

        if ((user.getCellphone() == null || user.getCellphone().isBlank()) && cellphone != null && !cellphone.isBlank()) {
            logger.info("[PROFILE-SYNC] Atualizando celular: {} -> {}", user.getCellphone(), cellphone);
            user.setCellphone(cellphone);
            updated = true;
        }

        if (updated) {
            logger.info("[PROFILE-SYNC] Salvando atualizações de perfil para usuario: {}", userId);
            userRepository.save(user);
        } else {
            logger.info("[PROFILE-SYNC] Nenhuma atualização necessária para usuario: {}", userId);
        }
    }
}
