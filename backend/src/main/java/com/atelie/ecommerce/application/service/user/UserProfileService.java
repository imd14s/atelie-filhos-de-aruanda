package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.user.dto.ChangePasswordRequest;
import com.atelie.ecommerce.api.user.dto.UserProfileResponse;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.media.MediaGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CommunicationService communicationService;
    private final MediaGateway mediaGateway;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        return mapToResponse(user);
    }

    private UserProfileResponse mapToResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole() != null ? user.getRole().name() : null)
                .photoUrl(user.getPhotoUrl())
                .googleId(user.getGoogleId())
                .emailVerified(user.getEmailVerified())
                .cellphone(user.getCellphone())
                .birthDate(user.getBirthDate())
                .gender(user.getGender())
                .build();
    }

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

        communicationService.sendAutomation(
                AutomationType.PASSWORD_CHANGE,
                user.getEmail(),
                Map.of("name", user.getName())
        );
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, com.atelie.ecommerce.api.user.dto.UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        if (request.getName() != null) user.setName(request.getName());
        if (request.getCellphone() != null) user.setCellphone(request.getCellphone());
        if (request.getDocument() != null) user.setDocument(request.getDocument());
        if (request.getDocumentType() != null) user.setDocumentType(request.getDocumentType());
        if (request.getBirthDate() != null) user.setBirthDate(request.getBirthDate());
        if (request.getGender() != null) user.setGender(request.getGender());

        return mapToResponse(userRepository.save(user));
    }

    /**
     * Atualiza a foto de perfil do usuário.
     * Deleta a foto anterior do storage se houver troca.
     * @param userId ID do usuário autenticado.
     * @param newPhotoUrl Nova URL da foto de perfil.
     */
    @Transactional
    public UserProfileResponse updatePhoto(UUID userId, String newPhotoUrl) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        // Deletar foto antiga do storage se existir e for diferente
        if (user.getPhotoUrl() != null && !user.getPhotoUrl().equals(newPhotoUrl)) {
            mediaGateway.delete(user.getPhotoUrl());
        }

        user.setPhotoUrl(newPhotoUrl);
        return mapToResponse(userRepository.save(user));
    }

    @Transactional
    public void updateProfileIfMissing(UUID userId, String document, String documentType, String cellphone) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        boolean updated = false;
        log.info("[PROFILE-SYNC] Verificando dados faltantes para usuario: {}. Doc: {}, Type: {}, Phone: {}", 
                userId, document, documentType, cellphone);

        if (shouldUpdateField(user.getDocument(), document)) {
            log.info("[PROFILE-SYNC] Atualizando documento: {} -> {}", user.getDocument(), document);
            user.setDocument(document);
            updated = true;
        }

        if (shouldUpdateField(user.getDocumentType(), documentType)) {
            log.info("[PROFILE-SYNC] Atualizando tipo documento: {} -> {}", user.getDocumentType(), documentType);
            user.setDocumentType(documentType);
            updated = true;
        }

        if (shouldUpdateField(user.getCellphone(), cellphone)) {
            log.info("[PROFILE-SYNC] Atualizando celular: {} -> {}", user.getCellphone(), cellphone);
            user.setCellphone(cellphone);
            updated = true;
        }

        if (updated) {
            log.info("[PROFILE-SYNC] Salvando atualizações de perfil para usuario: {}", userId);
            userRepository.save(user);
        } else {
            log.info("[PROFILE-SYNC] Nenhuma atualização necessária para usuario: {}", userId);
        }
    }

    private boolean shouldUpdateField(String currentValue, String newValue) {
        return (currentValue == null || currentValue.isBlank()) && newValue != null && !newValue.isBlank();
    }
}
