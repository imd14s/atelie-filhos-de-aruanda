package com.atelie.ecommerce.infrastructure.persistence.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditLog;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.infrastructure.TestContainersConfig;
import com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditLogEntity;
import com.atelie.ecommerce.infrastructure.persistence.audit.gateway.JpaAuditGateway;

/**
 * Filtros da auditoria contra PostgreSQL real (Testcontainers).
 *
 * <p>
 * O H2 aceita parâmetros nulos sem tipo; o PostgreSQL não. Este teste reproduz o
 * erro de produção em que qualquer filtro da página de auditoria retornava 500
 * ({@code function lower(bytea) does not exist}) porque filtros textuais não
 * informados eram enviados como NULL dentro de {@code LOWER(CONCAT(...))}.
 * Ignorado automaticamente quando não há Docker disponível.
 * </p>
 */
@DataJpaTest(properties = { "spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop" })
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ TestContainersConfig.class, JpaAuditGateway.class })
@Testcontainers(disabledWithoutDocker = true)
class AuditFilterPostgresIntegrationDDTTest {

	private static final Instant REFERENCE = Instant.parse("2026-12-03T15:00:00Z");

	@Autowired
	private JpaAuditLogRepository repository;

	@Autowired
	private JpaAuditGateway gateway;

	/**
	 * Recria a massa de dados: três logs com ação, recurso, autor e dia distintos.
	 */
	@BeforeEach
	void seedLogs() {
		repository.deleteAll();
		persistLog("error-product", AuditAction.ERROR, AuditResource.PRODUCT, "Ana Souza", "ana@test.com",
				REFERENCE);
		persistLog("create-order", AuditAction.CREATE, AuditResource.ORDER, "Bruno Lima", "bruno@test.com",
				REFERENCE.minus(1, ChronoUnit.DAYS));
		persistLog("warn-product", AuditAction.WARN, AuditResource.PRODUCT, "Carla Dias", "carla@test.com",
				REFERENCE.minus(5, ChronoUnit.DAYS));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("filterScenarios")
	@DisplayName("Cada filtro, isolado ou combinado, retorna apenas os logs esperados")
	void findByFilters_ShouldApplyEachFilterOnPostgres(FilterScenario scenario) {
		Page<AuditLog> page = gateway.findByFilters(scenario.action(), toStartInstant(scenario.startDate()),
				toEndInstant(scenario.endDate()), scenario.resource(), scenario.performedBy(),
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "timestamp", "logId")));

		assertThat(page.getContent()).extracting(AuditLog::getDetails)
				.containsExactlyElementsOf(scenario.expectedDetails());
	}

	/**
	 * Persiste um log com os campos usados pelos filtros.
	 *
	 * @param details   identificador legível do log
	 * @param action    ação auditada
	 * @param resource  recurso auditado
	 * @param userName  nome do autor
	 * @param userEmail e-mail do autor
	 * @param timestamp instante do registro
	 */
	private void persistLog(String details, AuditAction action, AuditResource resource, String userName,
			String userEmail, Instant timestamp) {
		repository.saveAndFlush(AuditLogEntity.builder().action(action).resource(resource)
				.resourceId("resource-" + details).details(details).performedByUserId("user-" + details)
				.performedByUserName(userName).performedByUserEmail(userEmail).timestamp(timestamp).build());
	}

	/**
	 * Converte a data inicial no início do dia no fuso do servidor.
	 *
	 * @param date data inicial ou nula
	 * @return instante inicial ou nulo
	 */
	private Instant toStartInstant(LocalDate date) {
		return date == null ? null : date.atStartOfDay(ZoneId.systemDefault()).toInstant();
	}

	/**
	 * Converte a data final no fim do dia no fuso do servidor.
	 *
	 * @param date data final ou nula
	 * @return instante final ou nulo
	 */
	private Instant toEndInstant(LocalDate date) {
		return date == null ? null : date.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant();
	}

	/**
	 * Cenário de filtro da auditoria.
	 *
	 * @param id              identificador do cenário
	 * @param action          ação exata ou nula
	 * @param resource        trecho do recurso ou nulo
	 * @param performedBy     trecho do nome/e-mail do autor ou nulo
	 * @param startDate       data inicial ou nula
	 * @param endDate         data final ou nula
	 * @param expectedDetails logs esperados, do mais recente para o mais antigo
	 */
	record FilterScenario(String id, String action, String resource, String performedBy, LocalDate startDate,
			LocalDate endDate, List<String> expectedDetails) {
		@Override
		public String toString() {
			return id;
		}
	}

	/**
	 * Cenários: cada filtro isolado (o caso que quebrava), combinações e sem resultado.
	 *
	 * @return fluxo de cenários
	 */
	static Stream<FilterScenario> filterScenarios() {
		LocalDate referenceDay = LocalDate.ofInstant(REFERENCE, ZoneId.systemDefault());
		return Stream.of(
				new FilterScenario("F01 só ação ERROR", "ERROR", null, null, null, null, List.of("error-product")),
				new FilterScenario("F02 só ação WARN", "WARN", null, null, null, null, List.of("warn-product")),
				new FilterScenario("F03 só recurso (parcial, minúsculo)", null, "prod", null, null, null,
						List.of("error-product", "warn-product")),
				new FilterScenario("F04 só autor por nome", null, null, "bruno", null, null, List.of("create-order")),
				new FilterScenario("F05 só autor por e-mail", null, null, "CARLA@", null, null,
						List.of("warn-product")),
				new FilterScenario("F06 só data inicial", null, null, null, referenceDay.minusDays(1), null,
						List.of("error-product", "create-order")),
				new FilterScenario("F07 só data final", null, null, null, null, referenceDay.minusDays(2),
						List.of("warn-product")),
				new FilterScenario("F08 período fechado", null, null, null, referenceDay.minusDays(1),
						referenceDay.minusDays(1), List.of("create-order")),
				new FilterScenario("F09 ação + recurso + período", "ERROR", "PRODUCT", null,
						referenceDay.minusDays(6), referenceDay, List.of("error-product")),
				new FilterScenario("F10 combinação sem resultado", "WARN", "ORDER", null, null, null, List.of()),
				new FilterScenario("F11 ação inválida é ignorada", "INEXISTENTE", null, null, null, null,
						List.of("error-product", "create-order", "warn-product")));
	}
}
