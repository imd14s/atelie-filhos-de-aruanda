package com.atelie.ecommerce.infrastructure.persistence.audit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditLogEntity;

/**
 * Testes de integração da ordenação e dos filtros da auditoria.
 *
 * <p>
 * Garante que a listagem sempre começa pelo registro mais recente, que logs
 * gravados no mesmo instante não se misturam entre páginas e que os filtros de
 * recurso e autor funcionam de fato no banco.
 * </p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(authorities = { "ROLE_ADMIN" })
class AuditOrderingIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JpaAuditLogRepository repository;

	private Instant referenceInstant;

	@BeforeEach
	void resetData() {
		repository.deleteAll();
		referenceInstant = Instant.parse("2026-12-01T12:00:00Z");
	}

	/**
	 * Persiste um log de auditoria com data e autor explícitos.
	 *
	 * @param details   texto identificador do registro no teste
	 * @param resource  recurso auditado
	 * @param userName  nome do autor
	 * @param userEmail e-mail do autor
	 * @param timestamp instante do registro
	 * @return id gerado para o registro
	 */
	private UUID persistLog(String details, AuditResource resource, String userName, String userEmail,
			Instant timestamp) {
		AuditLogEntity entity = AuditLogEntity.builder().action(AuditAction.CREATE).resource(resource)
				.resourceId("resource-" + details).details(details).performedByUserId("user-" + details)
				.performedByUserName(userName).performedByUserEmail(userEmail).timestamp(timestamp).build();
		return repository.saveAndFlush(entity).getLogId();
	}

	@Test
	@DisplayName("[ORD] Listagem deve retornar o log mais recente primeiro")
	void list_ShouldReturnMostRecentFirst() throws Exception {
		Instant oldest = referenceInstant.minus(2, ChronoUnit.HOURS);
		Instant middle = referenceInstant.minus(1, ChronoUnit.HOURS);
		Instant newest = referenceInstant;

		UUID oldestId = persistLog("oldest-log", AuditResource.USER, "Ana", "ana@test.com", oldest);
		UUID middleId = persistLog("middle-log", AuditResource.PRODUCT, "Bruno", "bruno@test.com", middle);
		UUID newestId = persistLog("newest-log", AuditResource.ORDER, "Carla", "carla@test.com", newest);

		mockMvc.perform(get("/api/admin/audit-logs").param("size", "10")).andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(newestId.toString()))
				.andExpect(jsonPath("$.content[1].id").value(middleId.toString()))
				.andExpect(jsonPath("$.content[2].id").value(oldestId.toString()));
	}

	@Test
	@DisplayName("[ORD] Logs com o mesmo instante devem usar o id como desempate")
	void list_ShouldUseIdAsTieBreaker() throws Exception {
		Instant sameInstant = referenceInstant;
		UUID firstId = persistLog("tie-first", AuditResource.USER, "Ana", "ana@test.com", sameInstant);
		UUID secondId = persistLog("tie-second", AuditResource.USER, "Bruno", "bruno@test.com", sameInstant);

		List<String> expectedOrder = List.of(firstId.toString(), secondId.toString()).stream()
				.sorted(Comparator.reverseOrder()).toList();

		mockMvc.perform(get("/api/admin/audit-logs").param("size", "10")).andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(expectedOrder.get(0)))
				.andExpect(jsonPath("$.content[1].id").value(expectedOrder.get(1)));
	}

	@Test
	@DisplayName("[FIL] Filtro de recurso deve ser parcial e ignorar maiúsculas/minúsculas")
	void list_ShouldFilterByResourcePartialAndCaseInsensitive() throws Exception {
		persistLog("product-log", AuditResource.PRODUCT, "Ana", "ana@test.com", referenceInstant);
		persistLog("order-log", AuditResource.ORDER, "Bruno", "bruno@test.com", referenceInstant);

		mockMvc.perform(get("/api/admin/audit-logs").param("resource", "prod").param("size", "10"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].details").value("product-log"))
				.andExpect(jsonPath("$.content[0].resource").value("PRODUCT"));
	}

	@Test
	@DisplayName("[FIL] Filtro de autor deve encontrar por nome e por e-mail")
	void list_ShouldFilterByAuthorNameOrEmail() throws Exception {
		persistLog("ana-log", AuditResource.USER, "Ana Souza", "ana.souza@test.com", referenceInstant);
		persistLog("bruno-log", AuditResource.USER, "Bruno Lima", "bruno.lima@test.com", referenceInstant);

		mockMvc.perform(get("/api/admin/audit-logs").param("performedBy", "souza").param("size", "10"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].details").value("ana-log"));

		mockMvc.perform(get("/api/admin/audit-logs").param("performedBy", "bruno.lima").param("size", "10"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].details").value("bruno-log"));
	}

	@Test
	@DisplayName("[FIL] Filtros combinados de ação, recurso e período devem ser aplicados juntos")
	void list_ShouldCombineActionResourceAndDateFilters() throws Exception {
		Instant insidePeriod = referenceInstant;
		Instant outsidePeriod = referenceInstant.minus(10, ChronoUnit.DAYS);

		persistLog("inside-log", AuditResource.PRODUCT, "Ana", "ana@test.com", insidePeriod);
		persistLog("outside-log", AuditResource.PRODUCT, "Ana", "ana@test.com", outsidePeriod);
		persistLog("other-resource-log", AuditResource.ORDER, "Ana", "ana@test.com", insidePeriod);

		mockMvc.perform(get("/api/admin/audit-logs").param("action", "CREATE").param("resource", "PRODUCT")
				.param("startDate", "2026-11-30").param("endDate", "2026-12-02").param("size", "10"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].details").value("inside-log"));
	}

	@Test
	@DisplayName("[ORD] Ordenação deve se manter estável entre páginas")
	void list_ShouldKeepOrderAcrossPages() throws Exception {
		UUID newestId = persistLog("page-newest", AuditResource.USER, "Ana", "ana@test.com",
				referenceInstant.minus(0, ChronoUnit.HOURS));
		UUID middleId = persistLog("page-middle", AuditResource.USER, "Ana", "ana@test.com",
				referenceInstant.minus(1, ChronoUnit.HOURS));
		UUID oldestId = persistLog("page-oldest", AuditResource.USER, "Ana", "ana@test.com",
				referenceInstant.minus(2, ChronoUnit.HOURS));

		mockMvc.perform(get("/api/admin/audit-logs").param("page", "0").param("size", "2"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(newestId.toString()))
				.andExpect(jsonPath("$.content[1].id").value(middleId.toString()));

		mockMvc.perform(get("/api/admin/audit-logs").param("page", "1").param("size", "2"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(oldestId.toString()))
				.andExpect(jsonPath("$.content.length()").value(1));
	}
}
