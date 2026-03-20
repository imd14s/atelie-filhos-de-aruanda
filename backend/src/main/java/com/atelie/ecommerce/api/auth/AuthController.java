package com.atelie.ecommerce.api.auth;

import com.atelie.ecommerce.api.auth.dto.*;
import com.atelie.ecommerce.application.service.auth.AuthService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;

@RestController
@RequestMapping("/api/auth") // Prefixo /api restaurado
public class AuthController {

    private final AuthService authService;

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    private void addTokenCookie(HttpServletResponse response, String token, String appId) {
        boolean isProd = "prod".equalsIgnoreCase(activeProfile);
        String cookieName = "dashboard".equalsIgnoreCase(appId) ? "auth_token_admin" : "auth_token_customer";
        // Cross-origin (Vercel↔Koyeb): SameSite=None + Secure obrigatório
        // Dev (localhost same-origin): SameSite=Lax é suficiente
        String sameSite = isProd ? "None" : "Lax";

        ResponseCookie cookie = ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(isProd) // Apenas HTTPS em Produção
                .path("/")
                .maxAge(7 * 24 * 60 * 60) // 7 dias
                .sameSite(sameSite)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearTokenCookie(HttpServletResponse response, String appId) {
        boolean isProd = "prod".equalsIgnoreCase(activeProfile);
        String cookieName = "dashboard".equalsIgnoreCase(appId) ? "auth_token_admin" : "auth_token_customer";
        String sameSite = isProd ? "None" : "Lax";

        ResponseCookie cookie = ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(isProd)
                .path("/")
                .maxAge(0) // Remove o cookie
                .sameSite(sameSite)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.registerCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/verify")
    public ResponseEntity<String> verify(@Valid @RequestBody VerifyRequest request) {
        String msg = authService.verifyCustomer(request);
        return ResponseEntity.ok(msg);
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Void> resendVerification(@RequestParam String email) {
        authService.resendVerificationCode(email);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/google")
    public ResponseEntity<LoginResponse> google(
            @Valid @RequestBody GoogleLoginRequest request, 
            @RequestHeader(value = "X-App-ID", defaultValue = "store") String appId,
            HttpServletResponse response) {
        LoginResponse loginResponse = authService.googleLogin(request, appId);
        addTokenCookie(response, loginResponse.getToken(), appId);
        return ResponseEntity.ok(loginResponse);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request, 
            @RequestHeader(value = "X-App-ID", defaultValue = "store") String appId,
            HttpServletResponse response) {
        LoginResponse loginResponse = authService.login(request, appId);
        addTokenCookie(response, loginResponse.getToken(), appId);
        return ResponseEntity.ok(loginResponse);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestHeader(value = "X-App-ID", defaultValue = "store") String appId,
            HttpServletResponse response) {
        clearTokenCookie(response, appId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<LoginResponse> me(@RequestHeader(value = "X-App-ID", defaultValue = "store") String appId) {
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String role = auth.getAuthorities().stream()
                .findFirst()
                .map(org.springframework.security.core.GrantedAuthority::getAuthority)
                .orElse("ROLE_CUSTOMER")
                .replace("ROLE_", "");

        // Validação estrita de Role baseada no X-App-ID
        if ("dashboard".equalsIgnoreCase(appId)) {
            if (!"ADMIN".equalsIgnoreCase(role) && !"EMPLOYEE".equalsIgnoreCase(role)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
        } else if ("store".equalsIgnoreCase(appId)) {
            if (!"CUSTOMER".equalsIgnoreCase(role)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
        } else {
             return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (auth.getPrincipal() instanceof com.atelie.ecommerce.infrastructure.security.UserPrincipal principal) {
             return ResponseEntity.ok(LoginResponse.builder()
                .id(java.util.UUID.fromString(principal.getId()))
                .name(principal.getName())
                .email(principal.getUsername())
                .role(role)
                .photoUrl(principal.getPhotoUrl())
                .emailVerified(true) // assume verified if they got a token
                .subscribedNewsletter(principal.isSubscribedNewsletter())
                .cellphone(principal.getCellphone())
                .document(principal.getDocument())
                .documentType(principal.getDocumentType())
                .birthDate(principal.getBirthDate())
                .gender(principal.getGender())
                .build());
        } else if (auth.getPrincipal() instanceof org.springframework.security.core.userdetails.UserDetails userDetails) {
             return ResponseEntity.ok(LoginResponse.builder()
                .name(userDetails.getUsername())
                .email(userDetails.getUsername())
                .role(role)
                .build());
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}
