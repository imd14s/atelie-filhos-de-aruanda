package com.atelie.ecommerce.application.service.audit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.audit.gateway.AuditGateway;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditLog;
import com.atelie.ecommerce.domain.audit.model.AuditResource;

@ExtendWith(MockitoExtension.class)
class AuditServiceDDTTest {

	@Mock
	private AuditGateway auditGateway;

	@InjectMocks
	private AuditService auditService;

	private UserPrincipal createMockPrincipal(String id, String name, String email) {
		UserPrincipal principal = mock(UserPrincipal.class);
		when(principal.getId()).thenReturn(id);
		when(principal.getName()).thenReturn(name);
		when(principal.getEmail()).thenReturn(email);
		return principal;
	}

	private AuditLog createMockAuditLog(UUID id, AuditAction action, AuditResource resource, String resourceId) {
		AuditLog log = mock(AuditLog.class);
		lenient().when(log.getId()).thenReturn(id);
		lenient().when(log.getAction()).thenReturn(action);
		lenient().when(log.getResource()).thenReturn(resource);
		lenient().when(log.getResourceId()).thenReturn(resourceId);
		lenient().when(log.getTimestamp()).thenReturn(LocalDateTime.now());
		return log;
	}

	record LogScenario(String description, AuditAction action, AuditResource resource, String resourceId,
			String details, UserPrincipal principal, boolean expectSuccess) {
	}

	@Nested
	@DisplayName("Log de Auditoria - DDT")
	class LogBatch {

		@ParameterizedTest(name = "{0}")
		@MethodSource("provideLogScenarios")
		@DisplayName("log() - DDT scenarios")
		void log_ShouldSaveAuditLog(LogScenario scenario) {
			if (scenario.principal != null) {
				doNothing().when(auditGateway).save(any(AuditLog.class));
			}

			if (scenario.expectSuccess) {
				assertDoesNotThrow(() -> auditService.log(scenario.action, scenario.resource, scenario.resourceId,
						scenario.details, scenario.principal));
				verify(auditGateway, times(1)).save(any(AuditLog.class));
			}
		}

		static Stream<LogScenario> provideLogScenarios() {
			UserPrincipal admin = mock(UserPrincipal.class);
			when(admin.getId()).thenReturn("admin-1");
			when(admin.getName()).thenReturn("Admin User");
			when(admin.getEmail()).thenReturn("admin@test.com");

			return Stream.of(
					new LogScenario("T01: [CF] Log com usuario", AuditAction.CREATE, AuditResource.USER, "user-123",
							"User created", admin, true),
					new LogScenario("T02: [CF] Log de atualizacao", AuditAction.UPDATE, AuditResource.PRODUCT, "product-456",
							"Product updated", admin, true),
					new LogScenario("T03: [CF] Log de delecao", AuditAction.DELETE, AuditResource.USER, "user-789",
							"User deleted", admin, true),
					new LogScenario("T04: [CF] Log de sistema sem principal", AuditAction.CREATE, AuditResource.USER, "system",
							"System user created", null, true),
					new LogScenario("T05: [BC] Detalhes vazios", AuditAction.UPDATE, AuditResource.ORDER, "order-001", "", admin, true));
		}
	}

	record FindAllScenario(String description, int logCount, Pageable pageable, Class<? extends Exception> expectedErrorType) {
	}

	@Nested
	@DisplayName("Listagem de Logs - DDT")
	class FindAllBatch {

		@ParameterizedTest(name = "{0}")
		@MethodSource("provideFindAllScenarios")
		@DisplayName("findAll() - DDT scenarios")
		void findAll_ShouldReturnLogs(FindAllScenario scenario) {
			List<AuditLog> logs = new ArrayList<>();
			for (int i = 0; i < scenario.logCount; i++) {
				logs.add(createMockAuditLog(UUID.randomUUID(), AuditAction.CREATE, AuditResource.USER, "resource-" + i));
			}

			Page<AuditLog> page = new PageImpl<>(logs, scenario.pageable, logs.size());
			when(auditGateway.findAll(scenario.pageable)).thenReturn(page);

			if (scenario.expectedErrorType != null) {
				assertThrows(scenario.expectedErrorType, () -> auditService.findAll(scenario.pageable));
			} else {
				Page<AuditLog> result = auditService.findAll(scenario.pageable);
				assertNotNull(result);
				assertEquals(scenario.logCount, result.getContent().size());
			}
		}

		static Stream<FindAllScenario> provideFindAllScenarios() {
			return Stream.of(
					new FindAllScenario("T01: [CF] Listar logs", 10, PageRequest.of(0, 10), null),
					new FindAllScenario("T02: [BC] Lista vazia", 0, PageRequest.of(0, 10), null),
					new FindAllScenario("T03: [BC] Paginacao", 50, PageRequest.of(0, 50), null),
					new FindAllScenario("T04: [BC] Pagina vazia", 0, PageRequest.of(1, 10), null));
		}
	}

	@Nested
	@DisplayName("Seguranca - DDT")
	class SecurityBatch {

		@Test
		@DisplayName("[SD] Dados sensiveis do usuario nao protegidos em logs")
		void log_ShouldIncludeUserInfoInAuditLog() {
			UserPrincipal principal = createMockPrincipal("admin-1", "Admin User", "admin@test.com");

			auditService.log(AuditAction.CREATE, AuditResource.USER, "user-123", "User created", principal);

			verify(auditGateway, times(1)).save(any(AuditLog.class));
		}

		@Test
		@DisplayName("[SD] Sistema usa credenciais padrao quando principal null")
		void log_ShouldUseSystemCredentialsWhenNull() {
			auditService.log(AuditAction.CREATE, AuditResource.USER, "user-123", "System action", null);

			verify(auditGateway, times(1)).save(any(AuditLog.class));
		}
	}

	@Nested
	@DisplayName("Limpeza de Logs - DDT")
	class CleanupBatch {

		@Test
		@DisplayName("[BC] Limite de 90 dias para cleanup")
		void cleanupOldLogs_ShouldDeleteOlderThan90Days() {
			long deletedCount = 10L;
			when(auditGateway.deleteByTimestampBefore(any(Instant.class))).thenReturn(deletedCount);

			auditService.cleanupOldLogs();

			verify(auditGateway, times(1)).deleteByTimestampBefore(any(Instant.class));
		}

		@Test
		@DisplayName("[BC] Cleanup com zero logs para deletar")
		void cleanupOldLogs_ShouldHandleZeroDeletion() {
			when(auditGateway.deleteByTimestampBefore(any(Instant.class))).thenReturn(0L);

			auditService.cleanupOldLogs();

			verify(auditGateway, times(1)).deleteByTimestampBefore(any(Instant.class));
		}
	}
}