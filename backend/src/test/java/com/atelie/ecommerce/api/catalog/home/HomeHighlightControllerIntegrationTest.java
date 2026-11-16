package com.atelie.ecommerce.api.catalog.home;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.dto.catalog.home.HomeHighlightResponse;
import com.atelie.ecommerce.application.service.catalog.home.HomeHighlightService;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Testes de integração dos endpoints de destaques da Home: contrato HTTP e
 * regras de acesso (público na vitrine, restrito a ADMIN no painel).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] HomeHighlightController - Integration Tests")
class HomeHighlightControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private HomeHighlightService homeHighlightService;

	@Test
	@DisplayName("[CF01] Vitrine publica lista os destaques sem autenticacao")
	void listPublicHighlights_ShouldReturnOkWithoutAuth() throws Exception {
		when(homeHighlightService.listHighlights(false)).thenReturn(List.of(buildHighlight(0)));

		mockMvc.perform(get("/api/home/highlights")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].variantId").exists())
				.andExpect(jsonPath("$[0].position").value(0));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF02] Admin lista os destaques incluindo variantes inativas")
	void listAdminHighlights_ShouldReturnOk() throws Exception {
		when(homeHighlightService.listHighlights(true)).thenReturn(List.of(buildHighlight(0)));

		mockMvc.perform(get("/api/admin/home-highlights")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].variantId").exists());
	}

	@Test
	@DisplayName("[CF03] Painel exige autenticacao")
	void listAdminHighlights_ShouldRequireAuthentication() throws Exception {
		mockMvc.perform(get("/api/admin/home-highlights")).andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	@DisplayName("[CF04] Cliente nao acessa o painel de destaques")
	void listAdminHighlights_ShouldForbidCustomer() throws Exception {
		mockMvc.perform(get("/api/admin/home-highlights")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF05] Admin substitui a lista de destaques na ordem informada")
	void replaceHighlights_ShouldPersistOrder() throws Exception {
		UUID firstId = UUID.randomUUID();
		UUID secondId = UUID.randomUUID();
		when(homeHighlightService.replaceHighlights(List.of(firstId, secondId)))
				.thenReturn(List.of(buildHighlight(0), buildHighlight(1)));

		String payload = objectMapper.writeValueAsString(java.util.Map.of("variantIds",
				List.of(firstId.toString(), secondId.toString())));

		mockMvc.perform(put("/api/admin/home-highlights").contentType(MediaType.APPLICATION_JSON).content(payload))
				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));

		verify(homeHighlightService).replaceHighlights(List.of(firstId, secondId));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF06] Payload invalido retorna 400")
	void replaceHighlights_ShouldRejectInvalidPayload() throws Exception {
		mockMvc.perform(put("/api/admin/home-highlights").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(java.util.Map.of("variantIds", "nao-e-lista"))))
				.andExpect(status().isBadRequest());
	}

	/**
	 * Constroi uma resposta de destaque para os cenários.
	 *
	 * @param position
	 *            Posicao do destaque.
	 * @return Resposta de destaque simulada.
	 */
	private HomeHighlightResponse buildHighlight(int position) {
		return new HomeHighlightResponse(UUID.randomUUID(), UUID.randomUUID(), "Produto", "produto", "SKU-1", "Azul",
				"M", BigDecimal.valueOf(49.90), null, "http://localhost:8000/api/local-media/exemplo.webp",
				List.of("http://localhost:8000/api/local-media/exemplo.webp"), List.of(), 10, Boolean.TRUE, position);
	}
}
