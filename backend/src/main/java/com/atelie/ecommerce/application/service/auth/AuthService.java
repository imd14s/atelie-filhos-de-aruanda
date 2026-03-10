package com.atelie.ecommerce.application.service.auth;

import com.atelie.ecommerce.api.auth.dto.LoginRequest;
import com.atelie.ecommerce.api.auth.dto.RegisterRequest;
import com.atelie.ecommerce.api.auth.dto.GoogleLoginRequest;
import com.atelie.ecommerce.api.auth.dto.LoginResponse;
import com.atelie.ecommerce.api.admin.dto.CreateUserDTO;
import com.atelie.ecommerce.api.common.exception.ConflictException;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.infrastructure.persistence.auth.UserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.EmailQueueRepository;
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
    private final EmailQueueRepository emailQueueRepository;
    private final CommunicationService communicationService;

    private final com.atelie.ecommerce.application.service.audit.AuditService auditService;

    public AuthService(AuthenticationManager authenticationManager,
            TokenProvider tokenProvider,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            EmailQueueRepository emailQueueRepository,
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
        UserEntity user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException(
                        "Usuário não encontrado."));

        // Validação estrita de Role baseada no App
        String role = user.getRole();
        if ("dashboard".equalsIgnoreCase(appId)) {
            if (!"ADMIN".equalsIgnoreCase(role) && !"EMPLOYEE".equalsIgnoreCase(role)) {
                log.warn("[AuthService] Tentativa de acesso negado ao Dashboard por CLIENTE: {}", request.getEmail());
                throw new AccessDeniedException("Acesso negado: Clientes não podem acessar o Dashboard.");
            }
        } else if ("store".equalsIgnoreCase(appId)) {
            if (!"CUSTOMER".equalsIgnoreCase(role)) {
                log.warn("[AuthService] Tentativa de acesso negado à Loja por ADMIN/EMPLOYEE: {}", request.getEmail());
                throw new AccessDeniedException("Acesso negado: Administradores e funcionários devem usar o Dashboard.");
            }
        } else {
            // Se appId for inválido ou ausente, bloqueia por segurança
            throw new AccessDeniedException("Identificador de aplicação inválido.");
        }

        if (!user.getEmailVerified()) {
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
                .role(user.getRole())
                .emailVerified(user.getEmailVerified())
                .photoUrl(user.getPhotoUrl())
                .googleId(user.getGoogleId())
                .build();
    }

    @Transactional
    public void registerCustomer(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("E-mail já cadastrado.");
        }

        String code = String.valueOf((int) (Math.random() * 900000) + 100000); // 6 digits

        UserEntity newUser = new UserEntity(
                request.getName(),
                request.getEmail(),
                passwordEncoder.encode(request.getPassword()),
                "CUSTOMER");
        newUser.setActive(false);
        newUser.setEmailVerified(false);
        newUser.setVerificationCode(code);

        userRepository.save(newUser);

        // Send Automation Email using CommunicationService
        communicationService.sendAutomation(
                AutomationType.USER_VERIFY,
                request.getEmail(),
                Map.of("code", code, "name", request.getName()));
    }

    @Transactional
    public String verifyCustomer(com.atelie.ecommerce.api.auth.dto.VerifyRequest request) {
        UserEntity user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException(
                        "Usuário não encontrado."));

        if (!request.getCode().equals(user.getVerificationCode())) {
            throw new IllegalArgumentException("Código inválido.");
        }

        user.setEmailVerified(true);
        user.setActive(true);
        user.setVerificationCode(null);
        userRepository.save(user);

        // Auto-login logic could be here, but for now we return a token
        Authentication auth = new UsernamePasswordAuthenticationToken(user.getEmail(), null,
                java.util.Collections.emptyList());
        // Note: For full auto-login we might need to bypass password check or use a
        // special token generation
        // For simplicity, let's just return "Verified" and force user to login, or
        // generate token if we can construct UserDetails

        return "Conta verificada com sucesso.";
    }

    @Transactional
    public LoginResponse googleLogin(GoogleLoginRequest request, String appId) {
        // Log para diagnóstico
        log.info("[AuthService] Google Login recebido para app {}: {}", appId, request);
        
        // ... (resto da lógica de resolução de email igual)
        String email = request.getEmail();
        String name = request.getName();

        if (email == null || email.isBlank()) {
             throw new IllegalArgumentException("Email Google não informado.");
        }

        final String resolvedEmail = email;
        final String resolvedName = name != null ? name : "Usuário Google";

        UserEntity user = userRepository.findByEmail(resolvedEmail).orElseGet(() -> {
            log.info("[AuthService] Criando novo usuário via Google: {} (CUSTOMER)", resolvedEmail);
            UserEntity newUser = new UserEntity(resolvedName, resolvedEmail, 
                passwordEncoder.encode("GOOGLE_OAUTH_" + UUID.randomUUID()), "CUSTOMER");
            newUser.setEmailVerified(true);
            newUser.setActive(true);
            return userRepository.save(newUser);
        });

        // Validação estrita de Role (igual ao login normal)
        String role = user.getRole();
        if ("dashboard".equalsIgnoreCase(appId)) {
            if (!"ADMIN".equalsIgnoreCase(role) && !"EMPLOYEE".equalsIgnoreCase(role)) {
                log.warn("[AuthService] Google Login negado para Dashboard (CLIENTE): {}", resolvedEmail);
                throw new AccessDeniedException("Acesso negado: Clientes não podem acessar o Dashboard.");
            }
        } else if ("store".equalsIgnoreCase(appId)) {
            if (!"CUSTOMER".equalsIgnoreCase(role)) {
                log.warn("[AuthService] Google Login negado para Loja (ADMIN/EMPLOYEE): {}", resolvedEmail);
                throw new AccessDeniedException("Acesso negado: Administradores e funcionários devem usar o Dashboard.");
            }
        } else {
            throw new AccessDeniedException("Identificador de aplicação inválido.");
        }

        // Atualiza dados se mudou...
        boolean changed = false;
        if (resolvedName != null && !resolvedName.equals(user.getName())) { user.setName(resolvedName); changed = true; }
        if (request.getPicture() != null && !request.getPicture().equals(user.getPhotoUrl())) { user.setPhotoUrl(request.getPicture()); changed = true; }
        
        if (changed) userRepository.save(user);

        UserPrincipal principal = UserPrincipal.create(user);
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        String token = tokenProvider.generateToken(auth);

        return LoginResponse.builder()
                .token(token)
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .emailVerified(user.getEmailVerified())
                .photoUrl(user.getPhotoUrl())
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
            if ("CUSTOMER".equalsIgnoreCase(user.getRole())) {
                throw new ConflictException("Este e-mail pertence a um CLIENTE e não pode ser usado na equipe.");
            }
            // Se já é funcionário/admin, poderia atualizar, mas para seguir a regra de imutabilidade simplificada:
            throw new ConflictException("Este membro já está cadastrado na equipe.");
        });

        String role = request.getRole() != null ? request.getRole() : "EMPLOYEE";

        UserEntity newUser = new UserEntity(
                request.getName(),
                request.getEmail(),
                passwordEncoder.encode(request.getPassword()),
                role);
        newUser.setEmailVerified(true);
        newUser.setActive(true);

        userRepository.save(newUser);
    }

    /**
     * Legacy register (kept for compatibility if needed, using old logic but
     * refined)
     */
    @Transactional
    public void register(RegisterRequest request) {
        // Redirect to customer register if no auth (Public)
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null
                && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            // Admin creating generic user?
            // Map to createEmployee logic or just old logic
            CreateUserDTO dto = new CreateUserDTO(request.getName(), request.getEmail(), request.getPassword(),
                    request.getRole());
            createEmployee(dto);
        } else {
            registerCustomer(request);
        }
    }
}
