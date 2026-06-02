package com.atelie.ecommerce.application.service.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;

/**
 * Serviço de Aplicação para Gestão de Usuários. Isola a lógica de orquestração
 * de usuários da infraestrutura e da API (CP-1.4).
 */
@Service
public class UserApplicationService {

	private static final Logger log = LoggerFactory.getLogger(UserApplicationService.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserApplicationService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	/**
	 * Sincroniza ou cria o usuário administrador inicial do sistema. Utilizado
	 * principalmente durante o bootstrap da aplicação.
	 */
	@Transactional
	public void syncAdminUser(String email, String password) {
		userRepository.findByEmail(email).ifPresentOrElse(existingUser -> {
			existingUser.setPassword(passwordEncoder.encode(password));
			existingUser.setRole(Role.ADMIN);
			userRepository.save(existingUser);
			log.info("🔒 Usuário Admin ('{}') sincronizado via UserApplicationService.", PiiMaskingUtil.maskEmail(email));
		}, () -> {
			User firstAdmin = User.builder().name("Administrator").email(email)
					.password(passwordEncoder.encode(password)).role(Role.ADMIN).emailVerified(true).active(true)
					.build();

			userRepository.save(firstAdmin);
			log.info("🚀 Primeiro Usuário Admin ('{}') criado via UserApplicationService.", PiiMaskingUtil.maskEmail(email));
		});
	}
}
