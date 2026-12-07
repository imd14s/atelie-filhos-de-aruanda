package com.atelie.ecommerce.api.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.api.admin.mapper.FiscalApiMapper;
import com.atelie.ecommerce.application.service.fiscal.FiscalSettingsService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceDraftService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceEmissionService;
import com.atelie.ecommerce.domain.fiscal.FiscalFixtures;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceStatus;
import com.atelie.ecommerce.infrastructure.security.CustomUserDetailsService;
import com.atelie.ecommerce.infrastructure.security.JwtAuthenticationFilter;
import com.atelie.ecommerce.infrastructure.security.TokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.micrometer.core.instrument.MeterRegistry;

/**
 * Testes da API administrativa de NF-e: acesso restrito ao admin, validações de
 * entrada e contratos de resposta.
 */
@WebMvcTest(AdminFiscalController.class)
@Import({com.atelie.ecommerce.infrastructure.config.security.SecurityConfig.class,
		com.atelie.ecommerce.infrastructure.security.AuthenticationConfig.class, FiscalApiMapper.class})
class AdminFiscalControllerDDTTest {

	/** Habilita o {@code @PreAuthorize} no contexto de teste. */
	@org.springframework.boot.test.context.TestConfiguration
	@org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
	static class TestConfig {

		/**
		 * Registro de métricas em memória usado pelo tratador global de erros.
		 *
		 * @return registro simples
		 */
		@org.springframework.context.annotation.Bean
		MeterRegistry meterRegistry() {
			return new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
		}
	}

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private ObjectMapper objectMapper;
	@Autowired
	private FiscalApiMapper mapper;

	@MockBean
	private FiscalSettingsService settingsService;
	@MockBean
	private InvoiceDraftService draftService;
	@MockBean
	private InvoiceEmissionService emissionService;
	@MockBean
	private TokenProvider tokenProvider;
	@MockBean
	private CustomUserDetailsService customUserDetailsService;
	@MockBean
	private PasswordEncoder passwordEncoder;
	@MockBean
	private JwtAuthenticationFilter jwtAuthenticationFilter;

	/**
	 * Faz o filtro JWT simulado apenas repassar a requisição (a autenticação vem
	 * do {@code @WithMockUser}).
	 *
	 * @throws Exception nunca, na simulação
	 */
	@BeforeEach
	void passThroughJwtFilter() throws Exception {
		doAnswer(invocation -> {
			FilterChain chain = invocation.getArgument(2);
			chain.doFilter(invocation.<ServletRequest>getArgument(0), invocation.<ServletResponse>getArgument(1));
			return null;
		}).when(jwtAuthenticationFilter).doFilter(any(), any(), any());
	}

	@Test
	@WithMockUser(roles = "EMPLOYEE")
	@DisplayName("H01: funcionário não acessa a configuração fiscal")
	void settings_Employee_ShouldBeForbidden() throws Exception {
		mockMvc.perform(get("/api/admin/fiscal/settings")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("H02: configuração devolve prontidão sem expor o certificado")
	void settings_Admin_ShouldReturnReadiness() throws Exception {
		when(settingsService.currentSettings())
				.thenReturn(FiscalFixtures.readySettings(FiscalEnvironment.HOMOLOGATION));
		when(settingsService.readiness()).thenReturn(List.of());

		mockMvc.perform(get("/api/admin/fiscal/settings")).andExpect(status().isOk())
				.andExpect(jsonPath("$.ready").value(true)).andExpect(jsonPath("$.certificateConfigured").value(true))
				.andExpect(jsonPath("$.certificatePfx").doesNotExist());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("H03: arquivo que não é .pfx/.p12 é recusado sem ler o conteúdo")
	void certificate_WrongExtension_ShouldBeRejected() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "certificado.txt", "text/plain", new byte[] {1});

		mockMvc.perform(multipart("/api/admin/fiscal/certificate").file(file).param("password", "senha").with(csrf()))
				.andExpect(status().isUnprocessableEntity());
		verify(settingsService, never()).uploadCertificate(any(), any(), any());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("H04: motivo de cancelamento curto é recusado na entrada")
	void cancel_ShortReason_ShouldBeRejected() throws Exception {
		mockMvc.perform(post("/api/admin/fiscal/invoices/" + UUID.randomUUID() + "/cancel").with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"curto\"}"))
				.andExpect(status().isUnprocessableEntity());
		verify(emissionService, never()).cancel(any(), any(), any());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("H05: emissão devolve 201 com a situação da Sefaz")
	void emit_Valid_ShouldReturnCreated() throws Exception {
		var draft = FiscalFixtures.readyDraft();
		FiscalInvoice invoice = new FiscalInvoice(UUID.randomUUID(), FiscalInvoiceSource.ORDER, draft.sourceId(), null,
				draft.sourceId().toString(), FiscalEnvironment.HOMOLOGATION, 1, 5L, "3526", "135",
				FiscalInvoiceStatus.AUTHORIZED, "100", "Autorizado", "Maria", FiscalFixtures.VALID_CPF,
				BigDecimal.TEN, "<nfeProc/>", draft, OffsetDateTime.now(), null, null, "admin", null, null);
		when(emissionService.emit(any(), any())).thenReturn(invoice);

		mockMvc.perform(post("/api/admin/fiscal/invoices").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(mapper.toPayload(draft)))).andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("AUTHORIZED")).andExpect(jsonPath("$.invoiceNumber").value(5))
				.andExpect(jsonPath("$.authorizedXml").doesNotExist());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("H06: filtro de situação inválido é recusado")
	void list_InvalidStatus_ShouldFail() throws Exception {
		mockMvc.perform(get("/api/admin/fiscal/invoices").param("status", "XPTO"))
				.andExpect(status().isUnprocessableEntity());
		verify(emissionService, never()).list(any(), any());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("H07: DANFE é servido como PDF")
	void danfe_ShouldReturnPdf() throws Exception {
		UUID invoiceId = UUID.randomUUID();
		var draft = FiscalFixtures.readyDraft();
		when(emissionService.findById(invoiceId)).thenReturn(new FiscalInvoice(invoiceId, FiscalInvoiceSource.ORDER,
				draft.sourceId(), null, "ref", FiscalEnvironment.HOMOLOGATION, 1, 5L, "3526", "135",
				FiscalInvoiceStatus.AUTHORIZED, "100", "ok", "Maria", FiscalFixtures.VALID_CPF, BigDecimal.TEN,
				"<nfeProc/>", draft, OffsetDateTime.now(), null, null, "admin", null, null));
		when(emissionService.danfe(eq(invoiceId))).thenReturn(new byte[] {37, 80, 68, 70});

		mockMvc.perform(get("/api/admin/fiscal/invoices/" + invoiceId + "/danfe")).andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.contentType(MediaType.APPLICATION_PDF));
	}
}
