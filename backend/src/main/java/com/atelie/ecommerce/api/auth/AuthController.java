package com.atelie.ecommerce.api.auth;

import java.time.Duration;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.auth.util.AuthCookieHelper;
import com.atelie.ecommerce.application.dto.auth.GoogleLoginRequest;
import com.atelie.ecommerce.application.dto.auth.IssuedRefreshToken;
import com.atelie.ecommerce.application.dto.auth.LoginRequest;
import com.atelie.ecommerce.application.dto.auth.LoginResponse;
import com.atelie.ecommerce.application.dto.auth.RegisterRequest;
import com.atelie.ecommerce.application.dto.auth.VerificationResponse;
import com.atelie.ecommerce.application.dto.auth.VerifyCodeRequest;
import com.atelie.ecommerce.application.dto.auth.VerifyCodeResponse;
import com.atelie.ecommerce.application.dto.auth.VerifyRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.auth.AuthService;
import com.atelie.ecommerce.application.service.auth.RefreshTokenService;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.exception.UnauthorizedException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private static final Duration REFRESH_TOKEN_DURATION = Duration.ofDays(30);

	private final AuthService authService;
	private final RefreshTokenService refreshTokenService;
	private final AuthCookieHelper cookieHelper;

	public AuthController(AuthService authService, RefreshTokenService refreshTokenService,
			AuthCookieHelper cookieHelper) {
		this.authService = authService;
		this.refreshTokenService = refreshTokenService;
		this.cookieHelper = cookieHelper;
	}

	@PostMapping("/register")
	public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
		authService.registerCustomer(request.getEmail(), request.getPassword(), request.getName(),
				request.getCellphone(), request.getBirthDate(), request.getGender());
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}

	@PostMapping("/verify")
	public ResponseEntity<VerificationResponse> verify(@Valid @RequestBody VerifyRequest request) {
		String message = authService.verifyCustomer(request.getEmail(), request.getCode());
		return ResponseEntity.ok(new VerificationResponse(message));
	}

	/**
	 * Endpoint de validação de código de verificação (Fase 2) - Expira em 5 minutos
	 * - Máximo 3 tentativas - Bloqueio temporário após exceder tentativas
	 */
	@PostMapping("/validate-code")
	public ResponseEntity<VerifyCodeResponse> validateCode(@Valid @RequestBody VerifyCodeRequest request) {
		VerifyCodeResponse response = authService.validateVerificationCode(request.getEmail(), request.getCode());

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
	public ResponseEntity<LoginResponse> google(@Valid @RequestBody GoogleLoginRequest request,
			@RequestHeader(value = "X-App-ID", defaultValue = "store") String appId, HttpServletRequest httpRequest,
			HttpServletResponse response) {
		LoginResponse loginResponse = authService.googleLogin(request, appId);
		issueSessionCookies(httpRequest, response, loginResponse, appId);
		return ResponseEntity.ok(loginResponse);
	}

	@PostMapping("/login")
	public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request,
			@RequestHeader(value = "X-App-ID", defaultValue = "store") String appId,
			HttpServletRequest httpRequest, HttpServletResponse response) {
		LoginResponse loginResponse = authService.login(request.getEmail(), request.getPassword(), appId);
		issueSessionCookies(httpRequest, response, loginResponse, appId);
		return ResponseEntity.ok(loginResponse);
	}

	@PostMapping("/refresh")
	public ResponseEntity<LoginResponse> refresh(
			@RequestHeader(value = "X-App-ID", defaultValue = "store") String appId, HttpServletRequest request,
			HttpServletResponse response) {
		String rawRefreshToken = cookieHelper.extractRefreshToken(request, appId);
		if (rawRefreshToken == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}

		try {
			IssuedRefreshToken rotated = refreshTokenService.rotate(rawRefreshToken, headerOrEmpty(request,
					"User-Agent"), clientIp(request), REFRESH_TOKEN_DURATION);
			LoginResponse loginResponse = authService.issueAccessTokenForRefresh(rotated.userId(), appId);

			cookieHelper.addTokenCookie(response, loginResponse.getToken(), appId);
			cookieHelper.addRefreshCookie(response, rotated.rawToken(), appId);
			return ResponseEntity.ok(loginResponse);
		} catch (UnauthorizedException ignored) {
			cookieHelper.clearRefreshCookie(response, appId);
			cookieHelper.clearTokenCookie(response, appId);
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(@RequestHeader(value = "X-App-ID", defaultValue = "store") String appId,
			HttpServletRequest request, HttpServletResponse response) {
		String rawRefreshToken = cookieHelper.extractRefreshToken(request, appId);
		if (rawRefreshToken != null) {
			refreshTokenService.revoke(rawRefreshToken);
		}
		cookieHelper.clearTokenCookie(response, appId);
		cookieHelper.clearRefreshCookie(response, appId);
		return ResponseEntity.ok().build();
	}

	@GetMapping("/me")
	public ResponseEntity<LoginResponse> getCurrentUser(@AuthenticationPrincipal UserPrincipal principal,
			@RequestHeader(value = "X-App-ID", defaultValue = "store") String appId) {

		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}

		// Delegar validação de acesso ao domínio/serviço
		authService.validateAppAccess(Role.valueOf(principal.getRole()), appId, principal.getEmail());

		return ResponseEntity.ok(authService.getUserProfile(principal.getEmail()));
	}

	private void issueSessionCookies(HttpServletRequest request, HttpServletResponse response,
			LoginResponse loginResponse, String appId) {
		cookieHelper.addTokenCookie(response, loginResponse.getToken(), appId);
		IssuedRefreshToken refreshToken = refreshTokenService.issue(loginResponse.getId(), appId,
				headerOrEmpty(request, "User-Agent"), clientIp(request), REFRESH_TOKEN_DURATION);
		cookieHelper.addRefreshCookie(response, refreshToken.rawToken(), appId);
	}

	private static String headerOrEmpty(HttpServletRequest request, String name) {
		String value = request.getHeader(name);
		return value == null ? "" : value;
	}

	private static String clientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			int comma = forwarded.indexOf(',');
			return comma > 0 ? forwarded.substring(0, comma).trim() : forwarded.trim();
		}
		return request.getRemoteAddr();
	}
}
