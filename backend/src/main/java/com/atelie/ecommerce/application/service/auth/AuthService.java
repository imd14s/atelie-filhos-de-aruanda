package com.atelie.ecommerce.application.service.auth;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.auth.GoogleLoginRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.infrastructure.service.GoogleAuthService;

@Service
@Slf4j
public class AuthService {

	private final AuthenticationManager authenticationManager;
	private final TokenProvider tokenProvider;
	private final PasswordEncoder passwordEncoder;
	private final UserRepository userRepository;
	private final CommunicationService communicationService;
	private final com.atelie.ecommerce.application.service.audit.AuditService auditService;
	private final GoogleAuthService googleAuthService;
	private final com.atelie.ecommerce.domain.order.repository.OrderRepository orderRepository;
	private final com.atelie.ecommerce.domain.marketing.gateway.CouponUserUsageGateway couponUserUsageGateway;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public AuthService(AuthenticationManager authenticationManager, TokenProvider tokenProvider,
			PasswordEncoder passwordEncoder, UserRepository userRepository,
			com.atelie.ecommerce.application.service.audit.AuditService auditService,
			CommunicationService communicationService, GoogleAuthService googleAuthService,
			com.atelie.ecommerce.domain.order.repository.OrderRepository orderRepository,
			com.atelie.ecommerce.domain.marketing.gateway.CouponUserUsageGateway couponUserUsageGateway) {
		this.authenticationManager = authenticationManager;
		this.tokenProvider = tokenProvider;
		this.passwordEncoder = passwordEncoder;
		this.userRepository = userRepository;
		this.auditService = auditService;
		this.communicationService = communicationService;
		this.googleAuthService = googleAuthService;
		this.orderRepository = orderRepository;
		this.couponUserUsageGateway = couponUserUsageGateway;
	}

@Transactional
public com.atelie.ecommerce.application.dto.auth.LoginResponse login(String email, String password, String appId) {
	User user = userRepository.findByEmail(email)
			.orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException("Invalid credentials."));

// Strict role validation based on the target Application (App-ID)
validateAppAccess(user.getRole(), appId, email);

if (Boolean.FALSE.equals(user.getEmailVerified())) {
throw new com.atelie.ecommerce.domain.exception.BusinessException(
"Please verify your email before logging in.");
}

// Validate brute force protection
validateLoginAttempts(user);

		try {
			Authentication authentication = authenticationManager
				.authenticate(new UsernamePasswordAuthenticationToken(email, password));

			String token = tokenProvider.generateToken(authentication);

			// Login successful - reset attempts
			user.setLoginAttempts(0);
			user.setLoginLockedUntil(null);
			userRepository.save(user);

			try {
				UserPrincipal principal = (authentication.getPrincipal() instanceof UserPrincipal)
					? (UserPrincipal) authentication.getPrincipal()
					: null;
auditService.log(com.atelie.ecommerce.domain.audit.model.AuditAction.LOGIN,
com.atelie.ecommerce.domain.audit.model.AuditResource.USER, email,
"Login realizado com sucesso no app: " + appId, principal);
} catch (Exception exception) {
log.error("Failed to audit login: {}", exception.getMessage());
}

return com.atelie.ecommerce.application.dto.auth.LoginResponse.builder().token(token).id(user.getId())
.name(user.getName()).email(user.getEmail()).role(user.getRole().name())
.emailVerified(user.getEmailVerified()).photoUrl(user.getPhotoUrl()).googleId(user.getGoogleId())
.subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
.cellphone(user.getCellphone()).document(user.getDocument()).documentType(user.getDocumentType())
.birthDate(user.getBirthDate()).gender(user.getGender()).build();
} catch (org.springframework.security.authentication.BadCredentialsException exception) {
// Record failed attempt
recordFailedLogin(user);
throw exception;
}
}

	@Transactional
	public void registerCustomer(String email, String password, String name, String cellphone, LocalDate birthDate,
			String gender) {

		userRepository.findByEmail(email).ifPresent(user -> {
			if (Boolean.TRUE.equals(user.getEmailVerified())) {
				throw new ConflictException("E-mail já cadastrado.");
			}

			// Cooldown de 1 minuto para re-registro/reenvio
			if (user.getVerificationSentAt() != null
					&& user.getVerificationSentAt().isAfter(LocalDateTime.now().minusMinutes(1))) {
				throw new com.atelie.ecommerce.domain.exception.BusinessException(
						"Aguarde 1 minuto antes de solicitar um novo código.");
			}

			String newCode = String.valueOf((int) (Math.random() * 900000) + 100000);
			user.setVerificationCode(newCode);
			user.setVerificationSentAt(LocalDateTime.now());
			userRepository.save(user);

			var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext
					.forVerification(user.getName() != null ? user.getName() : "Usuário", newCode);
			communicationService.sendAutomation(AutomationType.USER_VERIFY, user.getEmail(), emailContext);
		});

		if (userRepository.existsByEmail(email)) {
			return;
		}

		String code = String.valueOf((int) (Math.random() * 900000) + 100000);

		String resolvedName = name != null ? name : "Usuário";

		User newUser = User.builder().name(resolvedName).email(email).password(passwordEncoder.encode(password))
				.role(Role.CUSTOMER).active(false).emailVerified(false).verificationCode(code)
				.verificationSentAt(LocalDateTime.now()).birthDate(birthDate).gender(gender).cellphone(cellphone)
				.build();

		userRepository.save(newUser);

		var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forVerification(resolvedName, code);
		communicationService.sendAutomation(AutomationType.USER_VERIFY, email, emailContext);
	}

	@Transactional
	public void resendVerificationCode(String email) {
		User user = userRepository.findByEmail(email).orElseThrow(
				() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Usuário não encontrado."));

		if (Boolean.TRUE.equals(user.getEmailVerified())) {
			throw new com.atelie.ecommerce.domain.exception.BusinessException("Este e-mail já está verificado.");
		}

		if (user.getVerificationSentAt() != null
				&& user.getVerificationSentAt().isAfter(LocalDateTime.now().minusMinutes(1))) {
			throw new com.atelie.ecommerce.domain.exception.BusinessException(
					"Aguarde 1 minuto antes de solicitar um novo código.");
		}

		String newCode = String.valueOf((int) (Math.random() * 900000) + 100000);
		user.setVerificationCode(newCode);
		user.setVerificationSentAt(LocalDateTime.now());
		userRepository.save(user);

		var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext
				.forVerification(user.getName() != null ? user.getName() : "Usuário", newCode);
		communicationService.sendAutomation(AutomationType.USER_VERIFY, user.getEmail(), emailContext);
	}

	@Transactional
	public String verifyCustomer(String email, String verificationCode) {
		User user = userRepository.findByEmail(email).orElseThrow(
				() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Usuário não encontrado."));

		if (!verificationCode.equals(user.getVerificationCode())) {
			throw new IllegalArgumentException("Código inválido.");
		}

		user.setEmailVerified(true);
		user.setActive(true);
		user.setVerificationCode(null);
		userRepository.save(user);

		// The e-mail is now proven: rescue the purchase history made as a guest
		// (orders and coupon usages linked only by e-mail).
		rescueGuestHistory(user);

		return "Conta verificada com sucesso.";
	}

	/**
	 * Links past guest orders (and their coupon usages) made with the account
	 * e-mail to the account, so the visitor's purchase history appears in the
	 * account. Best-effort by design: a rescue failure is logged and NEVER
	 * blocks account activation.
	 *
	 * @param account the account being activated (active + verified)
	 */
	private void rescueGuestHistory(User account) {
		try {
			if (account.getId() == null || account.getEmail() == null || account.getEmail().isBlank()) {
				return;
			}
			int linkedOrders = orderRepository.linkGuestOrdersByEmail(account.getEmail().trim(), account.getId().toString());
			int linkedUsages = couponUserUsageGateway.linkGuestUsagesByEmail(account.getEmail().trim(), account.getId());
			if (linkedOrders > 0 || linkedUsages > 0) {
				log.info("[AuthService] Guest history rescued for {}: {} order(s), {} coupon usage(s) linked to account {}",
						com.atelie.ecommerce.core.util.PiiMaskingUtil.maskEmail(account.getEmail()),
						linkedOrders, linkedUsages, account.getId());
			}
		} catch (Exception exception) {
			log.error("[AuthService] Failed to rescue guest history for account {} — verification continues",
					account.getId(), exception);
		}
	}

	/**
	 * Valida código de verificação com regras de negócio (Fase 2): - Expira em 5
	 * minutos - Máximo 3 tentativas - Bloqueio temporário após exceder tentativas
	 */
	@Transactional
	public com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse validateVerificationCode(String email,
			String verificationCode) {

		User user = userRepository.findByEmail(email).orElseThrow(
				() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Usuário não encontrado."));

		// Verificar se está bloqueado temporariamente
		if (user.getVerificationCodeLockedUntil() != null
				&& user.getVerificationCodeLockedUntil().isAfter(LocalDateTime.now())) {
			return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(false,
					"Muitas tentativas. Aguarde até " + user.getVerificationCodeLockedUntil()
							+ " para tentar novamente.",
					null);
		}

		// Verificar expiração (5 minutos)
		if (user.getVerificationSentAt() != null
				&& user.getVerificationSentAt().plusMinutes(5).isBefore(LocalDateTime.now())) {
			return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(false,
					"Código expirado. Solicite um novo código.", null);
		}

		// Validar código
		if (!verificationCode.equals(user.getVerificationCode())) {
			// Incrementar tentativas
			int attempts = user.getVerificationCodeAttempts() != null ? user.getVerificationCodeAttempts() : 0;
			attempts++;
			user.setVerificationCodeAttempts(attempts);

			// Bloquear após 3 tentativas
			if (attempts >= 3) {
				user.setVerificationCodeLockedUntil(LocalDateTime.now().plusMinutes(15));
				user.setVerificationCodeAttempts(0);
				userRepository.save(user);
				return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(false,
						"Muitas tentativas incorretas. Sua conta foi bloqueada por 15 minutos.", null);
			}

			userRepository.save(user);
			return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(false,
					"Código inválido. Tentativas restantes: " + (3 - attempts), null);
		}

		// Código válido - verificar usuário
		user.setEmailVerified(true);
		user.setActive(true);
		user.setVerificationCode(null);
		user.setVerificationCodeAttempts(0);
		user.setVerificationCodeLockedUntil(null);
		userRepository.save(user);

		// The e-mail is now proven: rescue the purchase history made as a guest
		// (orders and coupon usages linked only by e-mail).
		rescueGuestHistory(user);

		// Gerar token de acesso
		String token = tokenProvider.generateToken(
				new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(email, null));

		return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(true, "Código verificado com sucesso.",
				token);
	}

    @Transactional
    public com.atelie.ecommerce.application.dto.auth.LoginResponse googleLogin(GoogleLoginRequest request, String appId) {
        GoogleUserInfo googleUser;

        if (request.getAccessToken() != null && !request.getAccessToken().isBlank()) {
            googleUser = googleAuthService.fetchUserInfoByAccessToken(request.getAccessToken());
        } else if (request.getIdToken() != null && !request.getIdToken().isBlank()) {
            googleUser = googleAuthService.validateIdToken(request.getIdToken());
        } else {
            throw new IllegalArgumentException("Google access token or ID token is required.");
        }

        if (googleUser.email() == null || googleUser.email().isBlank()) {
            throw new IllegalArgumentException("Google email cannot be blank.");
        }

        log.info("[AuthService] Google Login received for app {}: email={} (validated)", appId, PiiMaskingUtil.maskEmail(googleUser.email()));

        final String resolvedEmail = googleUser.email();
        final String resolvedName = googleUser.name() != null ? googleUser.name() : "Usuário Google";
        final String resolvedPicture = googleUser.picture();
        final String resolvedGoogleId = googleUser.googleId();

        Optional<User> existingAccount = userRepository.findByEmail(resolvedEmail);
        boolean accountCreatedNow = existingAccount.isEmpty();
        User user = existingAccount.orElseGet(() -> {
            log.info("[AuthService] Creating new user via Google: {} (CUSTOMER)", PiiMaskingUtil.maskEmail(resolvedEmail));
            User newUser = User.builder().name(resolvedName).email(resolvedEmail)
                    .password(passwordEncoder.encode("GOOGLE_OAUTH_" + UUID.randomUUID())).role(Role.CUSTOMER)
                    .emailVerified(true).active(true).build();
            return userRepository.save(newUser);
        });
        // Google already proves e-mail ownership: a brand-new account rescues
        // the guest purchase history made with this e-mail.
        if (accountCreatedNow) {
            rescueGuestHistory(user);
        }

        validateAppAccess(user.getRole(), appId, resolvedEmail);

        boolean changed = false;
        if (resolvedName != null && !resolvedName.equals(user.getName())) {
            user.setName(resolvedName);
            changed = true;
        }
        if (resolvedPicture != null && (user.getPhotoUrl() == null || user.getPhotoUrl().isBlank())) {
            user.setPhotoUrl(resolvedPicture);
            changed = true;
        }
        if (resolvedGoogleId != null && (user.getGoogleId() == null || !resolvedGoogleId.equals(user.getGoogleId()))) {
            user.setGoogleId(resolvedGoogleId);
            changed = true;
        }

        if (changed)
            userRepository.save(user);

        UserPrincipal principal = UserPrincipal.create(user);
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        String token = tokenProvider.generateToken(auth);

        return com.atelie.ecommerce.application.dto.auth.LoginResponse.builder().token(token).id(user.getId())
                .name(user.getName()).email(user.getEmail()).role(user.getRole().name())
                .emailVerified(user.getEmailVerified()).photoUrl(user.getPhotoUrl()).googleId(user.getGoogleId())
                .subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
                .cellphone(user.getCellphone()).document(user.getDocument()).documentType(user.getDocumentType())
                .birthDate(user.getBirthDate()).gender(user.getGender()).build();
    }

    /**
     * @deprecated Use {@link #googleLogin(GoogleLoginRequest, String)} instead.
     *             Kept for backward compatibility with idToken-only callers.
     */
    @Deprecated
    @Transactional
    public com.atelie.ecommerce.application.dto.auth.LoginResponse googleLogin(String idTokenString, String appId) {
		GoogleUserInfo googleUser = googleAuthService.validateIdToken(idTokenString);
		if (googleUser.email() == null || googleUser.email().isBlank()) {
			throw new IllegalArgumentException("Google email cannot be blank.");
		}

		log.info("[AuthService] Google Login received for app {}: email={} (validated)", appId, PiiMaskingUtil.maskEmail(googleUser.email()));

		final String resolvedEmail = googleUser.email();
		final String resolvedName = googleUser.name() != null ? googleUser.name() : "Usuário Google";
		final String resolvedPicture = googleUser.picture();
		final String resolvedGoogleId = googleUser.googleId();

		User user = userRepository.findByEmail(resolvedEmail).orElseGet(() -> {
			log.info("[AuthService] Creating new user via Google: {} (CUSTOMER)", PiiMaskingUtil.maskEmail(resolvedEmail));
			// Placeholder para satisfazer @NotNull password no schema. Usuários
			// criados via OAuth nunca usam essa senha — o sinal canônico de
			// "conta Google" é `googleId != null`, não o prefixo. Não use o prefixo
			// para detecção de origem.
			User newUser = User.builder().name(resolvedName).email(resolvedEmail)
					.password(passwordEncoder.encode("GOOGLE_OAUTH_" + UUID.randomUUID())).role(Role.CUSTOMER)
					.emailVerified(true).active(true).build();
			return userRepository.save(newUser);
		});

		// Strict role validation based on the target Application (App-ID)
		validateAppAccess(user.getRole(), appId, resolvedEmail);

		boolean changed = false;
		if (resolvedName != null && !resolvedName.equals(user.getName())) {
			user.setName(resolvedName);
			changed = true;
		}
		if (resolvedPicture != null && (user.getPhotoUrl() == null || user.getPhotoUrl().isBlank())) {
			user.setPhotoUrl(resolvedPicture);
			changed = true;
		}
		if (resolvedGoogleId != null && (user.getGoogleId() == null || !resolvedGoogleId.equals(user.getGoogleId()))) {
			user.setGoogleId(resolvedGoogleId);
			changed = true;
		}

		if (changed)
			userRepository.save(user);

		UserPrincipal principal = UserPrincipal.create(user);
		Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
		String token = tokenProvider.generateToken(auth);


		return com.atelie.ecommerce.application.dto.auth.LoginResponse.builder().token(token).id(user.getId())
				.name(user.getName()).email(user.getEmail()).role(user.getRole().name())
				.emailVerified(user.getEmailVerified()).photoUrl(user.getPhotoUrl()).googleId(user.getGoogleId())
				.subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
				.cellphone(user.getCellphone()).document(user.getDocument()).documentType(user.getDocumentType())
				.birthDate(user.getBirthDate()).gender(user.getGender()).build();
	}

@Transactional
public void createEmployee(String employeeName, String email, String password, String role, String cellphone,
LocalDate birthDate, String gender, UserPrincipal principal) {
boolean isAdmin = principal != null
				&& principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));

		if (!isAdmin) {
			throw new AccessDeniedException("Acesso negado: Apenas administradores podem gerenciar a equipe.");
		}

		userRepository.findByEmail(email).ifPresent(user -> {
			if (user.getRole() == Role.CUSTOMER) {
				throw new ConflictException("Este e-mail pertence a um CLIENTE e não pode ser usado na equipe.");
			}
			throw new ConflictException("Este membro já está cadastrado na equipe.");
		});

		Role userRole = role != null ? Role.valueOf(role.toUpperCase()) : Role.EMPLOYEE;

		User newUser = User.builder().name(employeeName).email(email).password(passwordEncoder.encode(password)).role(userRole)
				.emailVerified(true).active(true).birthDate(birthDate).gender(gender).cellphone(cellphone).build();

		userRepository.save(newUser);
	}

	@Transactional
	public void register(String email, String password, String userName, String role, String cellphone, LocalDate birthDate,
			String gender, UserPrincipal principal) {
		boolean isAdmin = principal != null
				&& principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));

		if (isAdmin) {
			createEmployee(userName, email, password, role, cellphone, birthDate, gender, principal);
		} else {
			registerCustomer(email, password, userName, cellphone, birthDate, gender);
		}
	}

	/**
	 * Mints a brand-new access JWT for the user identified by {@code userId}.
	 * Intended to be called by the refresh endpoint after RefreshTokenService
	 * has already validated and rotated the refresh token. Returns the same
	 * LoginResponse shape as a regular login so the controller can reuse the
	 * cookie/body wiring.
	 *
	 * Re-checks active status and app access on every call: a token rotation
	 * must never resurrect a banned or cross-app user.
	 */
	public com.atelie.ecommerce.application.dto.auth.LoginResponse issueAccessTokenForRefresh(UUID userId,
			String appId) {
		User user = userRepository.findById(userId).orElseThrow(
				() -> new com.atelie.ecommerce.domain.exception.UnauthorizedException("User no longer exists."));

		if (Boolean.FALSE.equals(user.getActive())) {
			throw new com.atelie.ecommerce.domain.exception.UnauthorizedException("User account is inactive.");
		}

		validateAppAccess(user.getRole(), appId, user.getEmail());

		UserPrincipal principal = UserPrincipal.create(user);
		Authentication authentication = new UsernamePasswordAuthenticationToken(principal, null,
				principal.getAuthorities());
		String token = tokenProvider.generateToken(authentication);

		return com.atelie.ecommerce.application.dto.auth.LoginResponse.builder().token(token).id(user.getId())
				.name(user.getName()).email(user.getEmail()).role(user.getRole().name())
				.emailVerified(user.getEmailVerified()).photoUrl(user.getPhotoUrl()).googleId(user.getGoogleId())
				.subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
				.cellphone(user.getCellphone()).document(user.getDocument()).documentType(user.getDocumentType())
				.birthDate(user.getBirthDate()).gender(user.getGender()).build();
	}

	public com.atelie.ecommerce.application.dto.auth.LoginResponse getUserProfile(String email) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException("User not found."));

		return com.atelie.ecommerce.application.dto.auth.LoginResponse.builder().id(user.getId()).name(user.getName())
				.email(user.getEmail()).role(user.getRole().name()).emailVerified(user.getEmailVerified())
				.photoUrl(user.getPhotoUrl()).googleId(user.getGoogleId())
				.subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
				.cellphone(user.getCellphone()).document(user.getDocument()).documentType(user.getDocumentType())
				.birthDate(user.getBirthDate()).gender(user.getGender()).build();
	}

	/**
	 * Validates if a user role has access to a specific application (Dashboard vs
	 * Store). This ensures cross-application security boundaries.
	 */
	public void validateAppAccess(Role role, String appId, String email) {
		if ("dashboard".equalsIgnoreCase(appId)) {
			if (role != Role.ADMIN && role != Role.EMPLOYEE) {
				log.warn("[AuthService] Access denied to Dashboard for CLIENT: {}", PiiMaskingUtil.maskEmail(email));
				sendCrossAppAccessAttemptAlert(email, "store", "dashboard");
				throw new AccessDeniedException("Access denied: Customers cannot access the Dashboard.");
			}
		} else if ("store".equalsIgnoreCase(appId)) {
			if (role != Role.CUSTOMER) {
				log.warn("[AuthService] Access denied to Store for ADMIN/EMPLOYEE: {}", PiiMaskingUtil.maskEmail(email));
				sendCrossAppAccessAttemptAlert(email, "dashboard", "store");
				throw new AccessDeniedException("Access denied: Staff must use the Dashboard.");
			}
		} else {
			throw new AccessDeniedException("Invalid application identifier.");
		}
	}

	private void sendCrossAppAccessAttemptAlert(String email, String sourceApp, String targetApp) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "CROSS_APP_ACCESS_ATTEMPT:" + (email == null ? "NA" : email);
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P3_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("account_masked", com.atelie.ecommerce.core.util.PiiMaskingUtil.maskEmail(email));
			context.put("source_app", sourceApp == null ? "" : sourceApp);
			context.put("target_app", targetApp == null ? "" : targetApp);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.CROSS_APP_ACCESS_ATTEMPT, context);
		} catch (Exception ignored) {
		}
	}

	private void validateLoginAttempts(User user) {
		LocalDateTime currentTime = LocalDateTime.now();

		Integer loginAttempts = user.getLoginAttempts();
		LocalDateTime lockedUntil = user.getLoginLockedUntil();

		if (loginAttempts != null && loginAttempts >= 10) {
			if (lockedUntil == null || lockedUntil.isBefore(currentTime)) {
				user.setLoginAttempts(0);
				user.setLoginLockedUntil(null);
				userRepository.save(user);
				return;
			}

			long minutesLeft = java.time.Duration.between(currentTime, lockedUntil).toMinutes();
			log.warn("[SECURITY] Brute force attempt detected. User {} blocked for {} more minutes",
				user.getEmail(), minutesLeft);
			throw new com.atelie.ecommerce.domain.exception.BusinessException(
				"Too many login attempts. Account temporarily blocked. Try again in " + minutesLeft + " minutes.");
		}

		if (lockedUntil != null && lockedUntil.isAfter(currentTime)) {
			long minutesLeft = java.time.Duration.between(currentTime, lockedUntil).toMinutes();
			log.warn("[SECURITY] Brute force attempt detected. User {} blocked for {} more minutes",
				user.getEmail(), minutesLeft);
			throw new com.atelie.ecommerce.domain.exception.BusinessException(
				"Too many login attempts. Account temporarily blocked. Try again in " + minutesLeft + " minutes.");
		}

		if (lockedUntil != null && lockedUntil.isBefore(currentTime)) {
			user.setLoginAttempts(0);
			user.setLoginLockedUntil(null);
			userRepository.save(user);
		}
	}

private void sendBruteForceAlert(String email, int attempts) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "SECURITY_BRUTE_FORCE:" + (email == null ? "NA" : email);
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P1_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("account_masked", com.atelie.ecommerce.core.util.PiiMaskingUtil.maskEmail(email));
			context.put("attempts", String.valueOf(attempts));
			context.put("client_ip", "N/A");
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.SECURITY_BRUTE_FORCE, context);
		} catch (Exception ignored) {
		}
	}

	@Transactional
	public void recordFailedLogin(User user) {
int attempts = user.getLoginAttempts() != null ? user.getLoginAttempts() : 0;
attempts++;

log.warn("[SECURITY] Failed login attempt {} for user {}", attempts, PiiMaskingUtil.maskEmail(user.getEmail()));

if (attempts >= 10) {
user.setLoginLockedUntil(LocalDateTime.now().plusMinutes(15));
log.warn("[SECURITY] User {} blocked after {} failed login attempts", PiiMaskingUtil.maskEmail(user.getEmail()), attempts);
sendBruteForceAlert(user.getEmail(), attempts);
}

user.setLoginAttempts(attempts);
userRepository.save(user);
}
}
