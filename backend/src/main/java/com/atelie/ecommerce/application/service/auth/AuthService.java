package com.atelie.ecommerce.application.service.auth;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.auth.LoginResponse;
import com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.dto.GoogleUserInfo;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.infrastructure.service.GoogleAuthService;

@Service
@Slf4j
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final TokenProvider tokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final JpaEmailQueueRepository emailQueueRepository;
    private final CommunicationService communicationService;
    private final com.atelie.ecommerce.application.service.audit.AuditService auditService;
    private final GoogleAuthService googleAuthService;

    public AuthService(AuthenticationManager authenticationManager,
            TokenProvider tokenProvider,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            JpaEmailQueueRepository emailQueueRepository,
            com.atelie.ecommerce.application.service.audit.AuditService auditService,
            CommunicationService communicationService,
            GoogleAuthService googleAuthService) {
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.emailQueueRepository = emailQueueRepository;
        this.auditService = auditService;
        this.communicationService = communicationService;
        this.googleAuthService = googleAuthService;
    }

public com.atelie.ecommerce.application.dto.auth.LoginResponse login(String email, String password, String appId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException(
                        "User not found."));

        // Strict role validation based on the target Application (App-ID)
        validateAppAccess(user.getRole(), appId, email);

if (Boolean.FALSE.equals(user.getEmailVerified())) {
        throw new com.atelie.ecommerce.domain.exception.BusinessException(
        "Please verify your email before logging in.");
    }

    validateLoginAttempts(user);

    Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, password));

        String token = tokenProvider.generateToken(auth);

        try {
                UserPrincipal principal = (auth.getPrincipal() instanceof UserPrincipal) ? (UserPrincipal) auth.getPrincipal() : null;
                auditService.log(
                        com.atelie.ecommerce.domain.audit.model.AuditAction.LOGIN,
                        com.atelie.ecommerce.domain.audit.model.AuditResource.USER,
                        email,
                        "Login realizado com sucesso no app: " + appId,
                        principal);
        } catch (Exception e) {
                log.error("Failed to audit login: {}", e.getMessage());
        }

        return com.atelie.ecommerce.application.dto.auth.LoginResponse.builder()
                .token(token)
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .emailVerified(user.getEmailVerified())
                .photoUrl(user.getPhotoUrl())
                .googleId(user.getGoogleId())
                .subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
                .cellphone(user.getCellphone())
                .document(user.getDocument())
                .documentType(user.getDocumentType())
                .birthDate(user.getBirthDate())
                .gender(user.getGender())
                .build();
    }

@Transactional
    public void registerCustomer(String email, String password, String name, String cellphone, LocalDate birthDate, String gender) {
        userRepository.findByEmail(email).ifPresent(user -> {
                if (Boolean.TRUE.equals(user.getEmailVerified())) {
                        throw new ConflictException("E-mail já cadastrado.");
                }

                // Cooldown de 1 minuto para re-registro/reenvio
                if (user.getVerificationSentAt() != null &&
                user.getVerificationSentAt().isAfter(LocalDateTime.now().minusMinutes(1))) {
                        throw new com.atelie.ecommerce.domain.exception.BusinessException(
                                "Aguarde 1 minuto antes de solicitar um novo código.");
                }

                String newCode = String.valueOf((int) (Math.random() * 900000) + 100000);
                user.setVerificationCode(newCode);
                user.setVerificationSentAt(LocalDateTime.now());
                userRepository.save(user);

                var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forVerification(
                        user.getName() != null ? user.getName() : "Usuário", newCode);
                communicationService.sendAutomation(
                        AutomationType.USER_VERIFY,
                        user.getEmail(),
                        emailContext);
        });

        if (userRepository.existsByEmail(email)) {
                return;
        }

        String code = String.valueOf((int) (Math.random() * 900000) + 100000);

        String resolvedName = name != null ? name : "Usuário";

        User newUser = User.builder()
                .name(resolvedName)
                .email(email)
                .password(passwordEncoder.encode(password))
                .role(Role.CUSTOMER)
                .active(false)
                .emailVerified(false)
                .verificationCode(code)
                .verificationSentAt(LocalDateTime.now())
                .birthDate(birthDate)
                .gender(gender)
                .cellphone(cellphone)
                .build();

        userRepository.save(newUser);

        var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forVerification(resolvedName, code);
        communicationService.sendAutomation(
                AutomationType.USER_VERIFY,
                email,
                emailContext);
    }

    @Transactional
    public void resendVerificationCode(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException(
                        "Usuário não encontrado."));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new com.atelie.ecommerce.domain.exception.BusinessException(
                    "Este e-mail já está verificado.");
        }

        if (user.getVerificationSentAt() != null && 
            user.getVerificationSentAt().isAfter(LocalDateTime.now().minusMinutes(1))) {
            throw new com.atelie.ecommerce.domain.exception.BusinessException(
                    "Aguarde 1 minuto antes de solicitar um novo código.");
        }

        String newCode = String.valueOf((int) (Math.random() * 900000) + 100000);
        user.setVerificationCode(newCode);
        user.setVerificationSentAt(LocalDateTime.now());
        userRepository.save(user);

        var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forVerification(
            user.getName() != null ? user.getName() : "Usuário", newCode);
        communicationService.sendAutomation(
                AutomationType.USER_VERIFY,
                user.getEmail(),
                emailContext);
    }

    @Transactional
    public String verifyCustomer(String email, String code) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException(
                        "Usuário não encontrado."));

        if (!code.equals(user.getVerificationCode())) {
            throw new IllegalArgumentException("Código inválido.");
        }

        user.setEmailVerified(true);
        user.setActive(true);
        user.setVerificationCode(null);
        userRepository.save(user);

        return "Conta verificada com sucesso.";
    }

    /**
     * Valida código de verificação com regras de negócio (Fase 2):
     * - Expira em 5 minutos
     * - Máximo 3 tentativas
     * - Bloqueio temporário após exceder tentativas
     */
    @Transactional
    public com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse validateVerificationCode(
            String email, String code) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException(
                        "Usuário não encontrado."));

        // Verificar se está bloqueado temporariamente
        if (user.getVerificationCodeLockedUntil() != null
                && user.getVerificationCodeLockedUntil().isAfter(LocalDateTime.now())) {
            return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(
                    false,
                    "Muitas tentativas. Aguarde até " + user.getVerificationCodeLockedUntil()
                            + " para tentar novamente.",
                    null);
        }

        // Verificar expiração (5 minutos)
        if (user.getVerificationSentAt() != null
                && user.getVerificationSentAt().plusMinutes(5).isBefore(LocalDateTime.now())) {
            return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(
                    false,
                    "Código expirado. Solicite um novo código.",
                    null);
        }

        // Validar código
        if (!code.equals(user.getVerificationCode())) {
            // Incrementar tentativas
            int attempts = user.getVerificationCodeAttempts() != null
                    ? user.getVerificationCodeAttempts()
                    : 0;
            attempts++;
            user.setVerificationCodeAttempts(attempts);

            // Bloquear após 3 tentativas
            if (attempts >= 3) {
                user.setVerificationCodeLockedUntil(LocalDateTime.now().plusMinutes(15));
                user.setVerificationCodeAttempts(0);
                userRepository.save(user);
                return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(
                        false,
                        "Muitas tentativas incorretas. Sua conta foi bloqueada por 15 minutos.",
                        null);
            }

            userRepository.save(user);
            return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(
                    false,
                    "Código inválido. Tentativas restantes: " + (3 - attempts),
                    null);
        }

        // Código válido - verificar usuário
        user.setEmailVerified(true);
        user.setActive(true);
        user.setVerificationCode(null);
        user.setVerificationCodeAttempts(0);
        user.setVerificationCodeLockedUntil(null);
        userRepository.save(user);

        // Gerar token de acesso
        String token = tokenProvider.generateToken(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        email, null));

        return new com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse(
                true,
                "Código verificado com sucesso.",
                token);
    }

@Transactional
    public com.atelie.ecommerce.application.dto.auth.LoginResponse googleLogin(String idTokenString, String appId) {
        GoogleUserInfo googleUser = googleAuthService.validateIdToken(idTokenString);

        log.info("[AuthService] Google Login received for app {}: email={} (validated)", appId, googleUser.email());

        final String resolvedEmail = googleUser.email();
        final String resolvedName = googleUser.name() != null ? googleUser.name() : "Usuário Google";
        final String resolvedPicture = googleUser.picture();
        final String resolvedGoogleId = googleUser.googleId();

        User user = userRepository.findByEmail(resolvedEmail).orElseGet(() -> {
                log.info("[AuthService] Creating new user via Google: {} (CUSTOMER)", resolvedEmail);
                User newUser = User.builder()
                        .name(resolvedName)
                        .email(resolvedEmail)
                        .password(passwordEncoder.encode("GOOGLE_OAUTH_" + UUID.randomUUID()))
                        .role(Role.CUSTOMER)
                        .emailVerified(true)
                        .active(true)
                        .build();
                return userRepository.save(newUser);
        });

        // Strict role validation based on the target Application (App-ID)
        validateAppAccess(user.getRole(), appId, resolvedEmail);

        boolean changed = false;
        if (resolvedName != null && !resolvedName.equals(user.getName())) { user.setName(resolvedName); changed = true; }
        if (resolvedPicture != null && (user.getPhotoUrl() == null || user.getPhotoUrl().isBlank())) {
                user.setPhotoUrl(resolvedPicture);
                changed = true;
        }
        if (resolvedGoogleId != null && (user.getGoogleId() == null || !resolvedGoogleId.equals(user.getGoogleId()))) {
                user.setGoogleId(resolvedGoogleId);
                changed = true;
        }

        if (changed) userRepository.save(user);

        UserPrincipal principal = UserPrincipal.create(user);
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        String token = tokenProvider.generateToken(auth);

        return com.atelie.ecommerce.application.dto.auth.LoginResponse.builder()
                .token(token)
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .emailVerified(user.getEmailVerified())
                .photoUrl(user.getPhotoUrl())
                .googleId(user.getGoogleId())
                .subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
                .cellphone(user.getCellphone())
                .document(user.getDocument())
                .documentType(user.getDocumentType())
                .birthDate(user.getBirthDate())
                .gender(user.getGender())
                .build();
    }

@Transactional
    public void createEmployee(String name, String email, String password, String role, String cellphone, LocalDate birthDate, String gender, UserPrincipal principal) {
        boolean isAdmin = principal != null
        && principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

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

        User newUser = User.builder()
                .name(name)
                .email(email)
                .password(passwordEncoder.encode(password))
                .role(userRole)
                .emailVerified(true)
                .active(true)
                .birthDate(birthDate)
                .gender(gender)
                .cellphone(cellphone)
                .build();

        userRepository.save(newUser);
    }

    @Transactional
    public void register(String email, String password, String name, String role, String cellphone, LocalDate birthDate, String gender, UserPrincipal principal) {
        boolean isAdmin = principal != null
        && principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
                createEmployee(name, email, password, role, cellphone, birthDate, gender, principal);
        } else {
                registerCustomer(email, password, name, cellphone, birthDate, gender);
        }
    }

    public com.atelie.ecommerce.application.dto.auth.LoginResponse getUserProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException(
                        "User not found."));

        return com.atelie.ecommerce.application.dto.auth.LoginResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .emailVerified(user.getEmailVerified())
                .photoUrl(user.getPhotoUrl())
                .googleId(user.getGoogleId())
                .subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
                .cellphone(user.getCellphone())
                .document(user.getDocument())
                .documentType(user.getDocumentType())
                .birthDate(user.getBirthDate())
                .gender(user.getGender())
                .build();
    }

    /**
     * Validates if a user role has access to a specific application (Dashboard vs Store).
     * This ensures cross-application security boundaries.
     */
    public void validateAppAccess(Role role, String appId, String email) {
        if ("dashboard".equalsIgnoreCase(appId)) {
            if (role != Role.ADMIN && role != Role.EMPLOYEE) {
                log.warn("[AuthService] Access denied to Dashboard for CLIENT: {}", email);
                throw new AccessDeniedException("Access denied: Customers cannot access the Dashboard.");
            }
        } else if ("store".equalsIgnoreCase(appId)) {
            if (role != Role.CUSTOMER) {
                log.warn("[AuthService] Access denied to Store for ADMIN/EMPLOYEE: {}", email);
                throw new AccessDeniedException("Access denied: Staff must use the Dashboard.");
            }
} else {
        throw new AccessDeniedException("Invalid application identifier.");
    }
}

    private void validateLoginAttempts(User user) {
        LocalDateTime currentTime = LocalDateTime.now();

        if (user.getLoginLockedUntil() != null && user.getLoginLockedUntil().isAfter(currentTime)) {
            long minutesLeft = java.time.Duration.between(currentTime, user.getLoginLockedUntil()).toMinutes();
            throw new com.atelie.ecommerce.domain.exception.BusinessException(
                    "Conta temporariamente bloqueada devido a múltiplas tentativas de login. Tente novamente em " + minutesLeft + " minutos.");
        }

        user.setLoginAttempts(0);
        user.setLoginLockedUntil(null);
    }

    public void recordFailedLogin(User user) {
        int attempts = user.getLoginAttempts() != null ? user.getLoginAttempts() : 0;
        attempts++;

        if (attempts >= 5) {
            user.setLoginLockedUntil(LocalDateTime.now().plusMinutes(15));
            log.warn("[SECURITY] Usuário {} bloqueado temporariamente após {} tentativas de login falhas", user.getEmail(), attempts);
        }

        user.setLoginAttempts(attempts);
        userRepository.save(user);
    }
}
