package com.atelie.ecommerce.application.service.user;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.auth.ChangePasswordRequest;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.user.dto.UserProfile;

@Service
public class UserProfileService {

	private static final Logger log = LoggerFactory.getLogger(UserProfileService.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final CommunicationService communicationService;
	private final MediaGateway mediaGateway;

	public UserProfileService(UserRepository userRepository, PasswordEncoder passwordEncoder,
			CommunicationService communicationService, MediaGateway mediaGateway) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.communicationService = communicationService;
		this.mediaGateway = mediaGateway;
	}

	@Transactional(readOnly = true)
	public UserProfile getProfile(UUID userId) {
		User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

		return UserProfile.fromDomain(user);
	}

	@Transactional
	public void changePassword(UUID userId, ChangePasswordRequest request) {
		if (!request.getNewPassword().equals(request.getConfirmPassword())) {
			throw new BusinessException("A nova senha e a confirmação não coincidem.");
		}

		User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

		if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
			throw new BusinessException("A senha atual está incorreta.");
		}

		user.setPassword(passwordEncoder.encode(request.getNewPassword()));
		userRepository.save(user);

		var emailContext = new EmailContext(user.getName() != null ? user.getName() : "Usuário", null, null, null, null,
				null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
		communicationService.sendAutomation(AutomationType.PASSWORD_CHANGE, user.getEmail(), emailContext);
	}

	@Transactional
	public UserProfile updateProfile(UUID userId,
			com.atelie.ecommerce.application.dto.user.UpdateProfileRequest request) {
		User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

		if (request.getName() != null)
			user.setName(request.getName());
		if (request.getCellphone() != null)
			user.setCellphone(request.getCellphone());
		if (request.getDocument() != null)
			user.setDocument(request.getDocument());
		if (request.getDocumentType() != null)
			user.setDocumentType(request.getDocumentType());
		if (request.getBirthDate() != null)
			user.setBirthDate(request.getBirthDate());
		if (request.getGender() != null)
			user.setGender(request.getGender());

		return UserProfile.fromDomain(userRepository.save(user));
	}

	@Transactional
	public UserProfile updatePhoto(UUID userId, String newPhotoUrl) {
		User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

		// Deletar foto antiga do storage se existir e for diferente
		if (user.getPhotoUrl() != null && !user.getPhotoUrl().equals(newPhotoUrl)) {
			mediaGateway.delete(user.getPhotoUrl());
		}

		user.setPhotoUrl(newPhotoUrl);
		return UserProfile.fromDomain(userRepository.save(user));
	}

	@Transactional
	public void updateProfileIfMissing(UUID userId, String document, String documentType, String cellphone) {
		User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

		boolean updated = false;
		log.info("[PROFILE-SYNC] Verificando dados faltantes para usuario: {}. Doc: {}, Type: {}, Phone: {}", userId,
				PiiMaskingUtil.maskDocument(document), documentType, PiiMaskingUtil.maskPhone(cellphone));

		if (shouldUpdateField(user.getDocument(), document)) {
			log.info("[PROFILE-SYNC] Atualizando documento: {} -> {}", PiiMaskingUtil.maskDocument(user.getDocument()),
					PiiMaskingUtil.maskDocument(document));
			user.setDocument(document);
			updated = true;
		}

		if (shouldUpdateField(user.getDocumentType(), documentType)) {
			log.info("[PROFILE-SYNC] Atualizando tipo documento: {} -> {}", user.getDocumentType(), documentType);
			user.setDocumentType(documentType);
			updated = true;
		}

		if (shouldUpdateField(user.getCellphone(), cellphone)) {
			log.info("[PROFILE-SYNC] Atualizando celular: {} -> {}", PiiMaskingUtil.maskPhone(user.getCellphone()),
					PiiMaskingUtil.maskPhone(cellphone));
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
