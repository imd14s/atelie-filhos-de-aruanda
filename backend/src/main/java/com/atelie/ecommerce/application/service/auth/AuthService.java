package com.atelie.ecommerce.application.service.auth;

import com.atelie.ecommerce.api.auth.dto.LoginRequest;
import com.atelie.ecommerce.api.auth.dto.RegisterRequest;
import com.atelie.ecommerce.api.auth.dto.GoogleLoginRequest;
import com.atelie.ecommerce.api.auth.dto.LoginResponse;
import com.atelie.ecommerce.api.admin.dto.CreateUserDTO;
import com.atelie.ecommerce.api.common.exception.ConflictException;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import java.time.LocalDateTime;
import java.time.LocalDate;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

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

    public AuthService(AuthenticationManager authenticationManager,
            TokenProvider tokenProvider,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            JpaEmailQueueRepository emailQueueRepository,
            com.atelie.ecommerce.application.service.audit.AuditService auditService,
            CommunicationService communicationService) {
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.emailQueueRepository = emailQueueRepository;
        this.auditService = auditService;
        this.communicationService = communicationService;
    }

    public LoginResponse login(LoginRequest request, String appId) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException(
                        "Usuário não encontrado."));

        // Validação estrita de Role baseada no App
        Role role = user.getRole();
        if ("dashboard".equalsIgnoreCase(appId)) {
            if (role != Role.ADMIN && role != Role.EMPLOYEE) {
                log.warn("[AuthService] Tentativa de acesso negado ao Dashboard por CLIENTE: {}", request.getEmail());
                throw new AccessDeniedException("Acesso negado: Clientes não podem acessar o Dashboard.");
            }
        } else if ("store".equalsIgnoreCase(appId)) {
            if (role != Role.CUSTOMER) {
                log.warn("[AuthService] Tentativa de acesso negado à Loja por ADMIN/EMPLOYEE: {}", request.getEmail());
                throw new AccessDeniedException("Acesso negado: Administradores e funcionários devem usar o Dashboard.");
            }
        } else {
            throw new AccessDeniedException("Identificador de aplicação inválido.");
        }

        if (Boolean.FALSE.equals(user.getEmailVerified())) {
            throw new com.atelie.ecommerce.api.common.exception.BusinessException(
                    "Por favor, verifique seu e-mail antes de realizar o login.");
        }

        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        String token = tokenProvider.generateToken(auth);

        try {
            SecurityContextHolder.getContext().setAuthentication(auth);
            auditService.log(
                    com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.LOGIN,
                    com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.USER,
                    request.getEmail(),
                    "Login realizado com sucesso no app: " + appId);
        } catch (Exception e) {
            log.error("Failed to audit login: {}", e.getMessage());
        }

        return LoginResponse.builder()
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
    public void registerCustomer(RegisterRequest request) {
        userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            if (Boolean.TRUE.equals(user.getEmailVerified())) {
                throw new ConflictException("E-mail já cadastrado.");
            }
            
            // Cooldown de 1 minuto para re-registro/reenvio
            if (user.getVerificationSentAt() != null && 
                user.getVerificationSentAt().isAfter(LocalDateTime.now().minusMinutes(1))) {
                throw new com.atelie.ecommerce.api.common.exception.BusinessException(
                    "Aguarde 1 minuto antes de solicitar um novo código.");
            }
            
            String newCode = String.valueOf((int) (Math.random() * 900000) + 100000);
            user.setVerificationCode(newCode);
            user.setVerificationSentAt(LocalDateTime.now());
            userRepository.save(user);
            
            communicationService.sendAutomation(
                AutomationType.USER_VERIFY,
                user.getEmail(),
                Map.of("code", newCode, "name", user.getName()));
        });

        if (userRepository.existsByEmail(request.getEmail())) {
            return;
        }

        String code = String.valueOf((int) (Math.random() * 900000) + 100000);

        String name = request.getName() != null ? request.getName() : "Usuário";

        User newUser = User.builder()
                .name(name)
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.CUSTOMER)
                .active(false)
                .emailVerified(false)
                .verificationCode(code)
                .verificationSentAt(LocalDateTime.now())
                .birthDate(request.getBirthDate())
                .gender(request.getGender())
                .cellphone(request.getCellphone())
                .build();

        userRepository.save(newUser);

        communicationService.sendAutomation(
                AutomationType.USER_VERIFY,
                request.getEmail(),
                Map.of("code", code, "name", name));
    }

    @Transactional
    public void resendVerificationCode(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException(
                        "Usuário não encontrado."));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new com.atelie.ecommerce.api.common.exception.BusinessException(
                    "Este e-mail já está verificado.");
        }

        if (user.getVerificationSentAt() != null && 
            user.getVerificationSentAt().isAfter(LocalDateTime.now().minusMinutes(1))) {
            throw new com.atelie.ecommerce.api.common.exception.BusinessException(
                    "Aguarde 1 minuto antes de solicitar um novo código.");
        }

        String newCode = String.valueOf((int) (Math.random() * 900000) + 100000);
        user.setVerificationCode(newCode);
        user.setVerificationSentAt(LocalDateTime.now());
        userRepository.save(user);

        communicationService.sendAutomation(
                AutomationType.USER_VERIFY,
                user.getEmail(),
                Map.of("code", newCode, "name", user.getName()));
    }

    @Transactional
    public String verifyCustomer(com.atelie.ecommerce.api.auth.dto.VerifyRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException(
                        "Usuário não encontrado."));

        if (!request.getCode().equals(user.getVerificationCode())) {
            throw new IllegalArgumentException("Código inválido.");
        }

        user.setEmailVerified(true);
        user.setActive(true);
        user.setVerificationCode(null);
        userRepository.save(user);

        return "Conta verificada com sucesso.";
    }

    @Transactional
    public LoginResponse googleLogin(GoogleLoginRequest request, String appId) {
        log.info("[AuthService] Google Login recebido para app {}: {}", appId, request);
        
        String email = request.getEmail();
        String name = request.getName();

        if (email == null || email.isBlank()) {
             throw new IllegalArgumentException("Email Google não informado.");
        }

        final String resolvedEmail = email;
        final String resolvedName = name != null ? name : "Usuário Google";

        User user = userRepository.findByEmail(resolvedEmail).orElseGet(() -> {
            log.info("[AuthService] Criando novo usuário via Google: {} (CUSTOMER)", resolvedEmail);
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

        Role role = user.getRole();
        if ("dashboard".equalsIgnoreCase(appId)) {
            if (role != Role.ADMIN && role != Role.EMPLOYEE) {
                log.warn("[AuthService] Google Login negado para Dashboard (CLIENTE): {}", resolvedEmail);
                throw new AccessDeniedException("Acesso negado: Clientes não podem acessar o Dashboard.");
            }
        } else if ("store".equalsIgnoreCase(appId)) {
            if (role != Role.CUSTOMER) {
                log.warn("[AuthService] Google Login negado para Loja (ADMIN/EMPLOYEE): {}", resolvedEmail);
                throw new AccessDeniedException("Acesso negado: Administradores e funcionários devem usar o Dashboard.");
            }
        } else {
            throw new AccessDeniedException("Identificador de aplicação inválido.");
        }

        boolean changed = false;
        if (resolvedName != null && !resolvedName.equals(user.getName())) { user.setName(resolvedName); changed = true; }
        // Só atualiza a foto via Google se o usuário ainda não tiver uma foto definida
        if (request.getPicture() != null && (user.getPhotoUrl() == null || user.getPhotoUrl().isBlank())) {
            user.setPhotoUrl(request.getPicture());
            changed = true;
        }
        
        if (changed) userRepository.save(user);

        UserPrincipal principal = UserPrincipal.create(user);
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        String token = tokenProvider.generateToken(auth);

        return LoginResponse.builder()
                .token(token)
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .emailVerified(user.getEmailVerified())
                .photoUrl(user.getPhotoUrl())
                .subscribedNewsletter(Boolean.TRUE.equals(user.getSubscribedNewsletter()))
                .cellphone(user.getCellphone())
                .document(user.getDocument())
                .documentType(user.getDocumentType())
                .birthDate(user.getBirthDate())
                .gender(user.getGender())
                .build();
    }

    @Transactional
    public void createEmployee(com.atelie.ecommerce.api.admin.dto.CreateUserDTO request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null
                && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
             throw new AccessDeniedException("Acesso negado: Apenas administradores podem gerenciar a equipe.");
        }

        userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            if (user.getRole() == Role.CUSTOMER) {
                throw new ConflictException("Este e-mail pertence a um CLIENTE e não pode ser usado na equipe.");
            }
            throw new ConflictException("Este membro já está cadastrado na equipe.");
        });

        Role role = request.getRole() != null ? Role.valueOf(request.getRole().toUpperCase()) : Role.EMPLOYEE;

        User newUser = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .emailVerified(true)
                .active(true)
                .birthDate(request.getBirthDate())
                .gender(request.getGender())
                .cellphone(request.getCellphone())
                .build();

        userRepository.save(newUser);
    }

    @Transactional
    public void register(RegisterRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null
                && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            CreateUserDTO dto = new CreateUserDTO(request.getName(), request.getEmail(), request.getPassword(),
                    request.getRole(), request.getCellphone(), request.getBirthDate(), request.getGender());
            createEmployee(dto);
        } else {
            registerCustomer(request);
        }
    }

    public LoginResponse getUserProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException(
                        "Usuário não encontrado."));

        return LoginResponse.builder()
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
}
