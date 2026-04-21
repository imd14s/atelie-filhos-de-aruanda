package com.atelie.ecommerce.api.auth;
import com.atelie.ecommerce.api.auth.util.AuthCookieHelper;
import com.atelie.ecommerce.application.dto.auth.*;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.auth.AuthService;
import com.atelie.ecommerce.domain.auth.model.Role;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;





@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieHelper cookieHelper;

    public AuthController(AuthService authService, AuthCookieHelper cookieHelper) {
        this.authService = authService;
        this.cookieHelper = cookieHelper;
    }

@PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.registerCustomer(
                request.getEmail(),
                request.getPassword(),
                request.getName(),
                request.getCellphone(),
                request.getBirthDate(),
                request.getGender()
        );
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/verify")
    public ResponseEntity<VerificationResponse> verify(@Valid @RequestBody VerifyRequest request) {
        String msg = authService.verifyCustomer(request.getEmail(), request.getCode());
        return ResponseEntity.ok(new VerificationResponse(msg));
    }

    /**
     * Endpoint de validação de código de verificação (Fase 2)
     * - Expira em 5 minutos
     * - Máximo 3 tentativas
     * - Bloqueio temporário após exceder tentativas
     */
    @PostMapping("/validate-code")
    public ResponseEntity<VerifyCodeResponse> validateCode(@Valid @RequestBody VerifyCodeRequest request) {
        VerifyCodeResponse response = authService.validateVerificationCode(
                request.getEmail(), request.getCode());
        
        if (response.isValid()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
    }

    @PostMapping("/verification-codes/resend")
    public ResponseEntity<Void> resendVerification(@RequestParam String email) {
        authService.resendVerificationCode(email);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/sessions/google")
    public ResponseEntity<LoginResponse> google(
            @Valid @RequestBody GoogleLoginRequest request,
            @RequestHeader(value = "X-App-ID", defaultValue = "store") String appId,
            HttpServletResponse response) {
        String idToken = request.getIdToken();
        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException("Google ID token is required.");
        }
        LoginResponse loginResponse = authService.googleLogin(idToken, appId);
        cookieHelper.addTokenCookie(response, loginResponse.getToken(), appId);
        return ResponseEntity.ok(loginResponse);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            @RequestHeader(value = "X-App-ID", defaultValue = "store") String appId,
            HttpServletResponse response) {
        LoginResponse loginResponse = authService.login(request.getEmail(), request.getPassword(), appId);
        cookieHelper.addTokenCookie(response, loginResponse.getToken(), appId);
        return ResponseEntity.ok(loginResponse);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestHeader(value = "X-App-ID", defaultValue = "store") String appId,
            HttpServletResponse response) {
        cookieHelper.clearTokenCookie(response, appId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<LoginResponse> me(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestHeader(value = "X-App-ID", defaultValue = "store") String appId) {
        
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // Delegar validação de acesso ao domínio/serviço
        authService.validateAppAccess(
            Role.valueOf(principal.getRole()), 
            appId, 
            principal.getEmail()
        );

        return ResponseEntity.ok(authService.getUserProfile(principal.getEmail()));
    }
}
