package com.atelie.ecommerce.api.common.exception;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import com.atelie.ecommerce.application.dto.common.ErrorResponse;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.UnauthorizedException;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

@DisplayName("GlobalExceptionHandler DDT Tests")
class GlobalExceptionHandlerDDTTest {

	private GlobalExceptionHandler handler;
	private MockHttpServletRequest request;

	@BeforeEach
	void setUp() {
		MeterRegistry meterRegistry = new SimpleMeterRegistry();
		handler = new GlobalExceptionHandler(meterRegistry);
		request = new MockHttpServletRequest();
		request.setRequestURI("/api/test");
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("exceptionScenarios")
	@DisplayName("[DDT] Exception handling and RFC 7807 compliance")
	void handleException_Scenarios(ExceptionScenario scenario) {
		ResponseEntity<ErrorResponse> response = triggerHandler(scenario.exception);

		assertNotNull(response);
		assertEquals(scenario.expectedStatus, response.getStatusCode());
		
		ErrorResponse body = response.getBody();
		assertNotNull(body);
		assertEquals(scenario.expectedStatus.value(), body.getStatus());
		assertTrue(body.getTitle().contains(scenario.expectedTitlePart));
		assertEquals("/api/test", body.getInstance());
		
		if (scenario.expectStackTraceHidden) {
			// In production or standard error response, we don't return stack traces in ErrorResponse fields
			// and definitely not in the message if it's a generic 500.
			if (scenario.expectedStatus == HttpStatus.INTERNAL_SERVER_ERROR) {
				assertFalse(body.getDetail().contains("Exception"), "Stack trace or internal details should not leak in 500 errors");
			}
		}
	}

	private ResponseEntity<ErrorResponse> triggerHandler(Exception exception) {
		if (exception instanceof NotFoundException ex) return handler.handleNotFound(ex, request);
		if (exception instanceof BusinessException ex) return handler.handleBusinessException(ex, request);
		if (exception instanceof ConflictException ex) return handler.handleConflict(ex, request);
		if (exception instanceof UnauthorizedException ex) return handler.handleUnauthorized(ex, request);
		if (exception instanceof ForbiddenException ex) return handler.handleForbidden(ex, request);
		if (exception instanceof AccessDeniedException ex) return handler.handleAccessDenied(ex, request);
		if (exception instanceof BadCredentialsException ex) return handler.handleBadCredentials(ex, request);
		if (exception instanceof IllegalArgumentException ex) return handler.handleIllegalArgument(ex, request);
		
		// Generic exception handler (usually handleAllExceptions or similar)
		return handler.handleGenericException(exception, request);
	}

	private static Stream<Arguments> exceptionScenarios() {
		return Stream.of(
				// [CF] Caminho Feliz - Erros comuns
				Arguments.of(new ExceptionScenario("CF-01", "Recurso não encontrado", new NotFoundException("User not found"), HttpStatus.NOT_FOUND, "Não Encontrado", true)),
				Arguments.of(new ExceptionScenario("CF-02", "Regra de negócio violada", new BusinessException("Invalid state"), HttpStatus.UNPROCESSABLE_ENTITY, "Negócio", true)),
				
				// [BC] Boundary Cases - Conflict & Params
				Arguments.of(new ExceptionScenario("BC-01", "Conflito de dados", new ConflictException("Already exists"), HttpStatus.CONFLICT, "Conflito", true)),
				Arguments.of(new ExceptionScenario("BC-02", "Argumento inválido", new IllegalArgumentException("Invalid ID"), HttpStatus.UNPROCESSABLE_ENTITY, "Argumento", true)),
				
				// [SI] Security Invariants
				Arguments.of(new ExceptionScenario("SI-01", "Token expirado/ausente", new UnauthorizedException("Token missing"), HttpStatus.UNAUTHORIZED, "Autorizado", true)),
				Arguments.of(new ExceptionScenario("SI-02", "Acesso proibido (Domain)", new ForbiddenException("No permission"), HttpStatus.FORBIDDEN, "Negado", true)),
				Arguments.of(new ExceptionScenario("SI-03", "Acesso negado (Security)", new AccessDeniedException("Access Denied"), HttpStatus.FORBIDDEN, "Negado", true)),
				Arguments.of(new ExceptionScenario("SI-04", "Credenciais incorretas", new BadCredentialsException("Wrong pass"), HttpStatus.UNAUTHORIZED, "Credenciais", true)),
				
				// [SD] Security Default - 500 Error
				Arguments.of(new ExceptionScenario("SD-01", "Erro interno genérico", new RuntimeException("DB Connection failed"), HttpStatus.INTERNAL_SERVER_ERROR, "Interno", true))
		);
	}

	record ExceptionScenario(
			String id,
			String description,
			Exception exception,
			HttpStatus expectedStatus,
			String expectedTitlePart,
			boolean expectStackTraceHidden
	) {
		@Override
		public String toString() {
			return id + " - " + description;
		}
	}
}
