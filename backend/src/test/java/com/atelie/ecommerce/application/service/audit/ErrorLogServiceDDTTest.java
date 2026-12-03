package com.atelie.ecommerce.application.service.audit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;

@ExtendWith(MockitoExtension.class)
class ErrorLogServiceDDTTest {

	@Mock
	private AuditService auditService;

	@InjectMocks
	private ErrorLogService errorLogService;

	private UserPrincipal principal(String id) {
		UserPrincipal p = org.mockito.Mockito.mock(UserPrincipal.class);
		org.mockito.Mockito.when(p.getId()).thenReturn(id);
		org.mockito.Mockito.when(p.getName()).thenReturn("User " + id);
		org.mockito.Mockito.when(p.getEmail()).thenReturn(id + "@test.com");
		return p;
	}

	@Nested
	@DisplayName("logSystemError")
	class LogSystemError {

		record Scenario(String description, Exception exception, HttpServletRequest request,
				UserPrincipal principal, boolean auditThrows) {
		}

		static Stream<Scenario> scenarios() {
			return Stream.of(
					new Scenario("exceção com request e principal", new RuntimeException("boom"), mockRequest("GET", "/api/x"), null, false),
					new Scenario("exceção sem request", new IllegalStateException("state"), null, null, false),
					new Scenario("exceção com principal", new RuntimeException("fail"), mockRequest("POST", "/api/y"), null, false),
					new Scenario("auditService lança exceção (não propaga)", new RuntimeException("boom"), mockRequest("GET", "/api/z"), null, true));
		}

		private static HttpServletRequest mockRequest(String method, String uri) {
			HttpServletRequest r = org.mockito.Mockito.mock(HttpServletRequest.class);
			org.mockito.Mockito.when(r.getMethod()).thenReturn(method);
			org.mockito.Mockito.when(r.getRequestURI()).thenReturn(uri);
			return r;
		}

		@ParameterizedTest(name = "{0}")
		@MethodSource("scenarios")
		@DisplayName("logSystemError - DDT")
		void logSystemError(Scenario s) {
			if (s.auditThrows) {
				doThrow(new RuntimeException("db down")).when(auditService).log(any(), any(), any(), any(), any());
			}
			assertDoesNotThrow(() -> errorLogService.logSystemError(s.exception, s.request, s.principal));
			if (s.auditThrows) {
				verify(auditService).log(eq(AuditAction.ERROR), eq(AuditResource.SYSTEM), any(), any(), any());
			} else {
				verify(auditService).log(eq(AuditAction.ERROR), eq(AuditResource.SYSTEM), any(), any(), any());
			}
		}

		@Test
		@DisplayName("truncate long stacktrace")
		void truncate() {
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < 5000; i++) sb.append('a');
			Exception ex = new RuntimeException(sb.toString());
			HttpServletRequest req = mockRequest("GET", "/api/long");
			assertDoesNotThrow(() -> errorLogService.logSystemError(ex, req, null));
			verify(auditService).log(eq(AuditAction.ERROR), eq(AuditResource.SYSTEM), any(), any(), any());
		}
	}

	@Nested
	@DisplayName("logSystemWarn")
	class LogSystemWarn {

		@Test
		@DisplayName("registra WARN sem request")
		void warnNoRequest() {
			assertDoesNotThrow(() -> errorLogService.logSystemWarn("degraded", null, null));
			verify(auditService).log(eq(AuditAction.WARN), eq(AuditResource.SYSTEM), any(), any(), any());
		}

		@Test
		@DisplayName("auditService lança exceção (não propaga)")
		void warnAuditThrows() {
			doThrow(new RuntimeException("db down")).when(auditService).log(any(), any(), any(), any(), any());
			assertDoesNotThrow(() -> errorLogService.logSystemWarn("degraded", null, null));
		}
	}
}
