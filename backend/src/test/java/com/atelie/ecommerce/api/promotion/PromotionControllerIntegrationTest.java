package com.atelie.ecommerce.api.promotion;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.dto.promotion.CreatePromotionRequest;
import com.atelie.ecommerce.application.dto.promotion.PromotionItemResponse;
import com.atelie.ecommerce.application.dto.promotion.PromotionResponse;
import com.atelie.ecommerce.application.dto.promotion.ReorderPromotionsRequest;
import com.atelie.ecommerce.application.dto.promotion.UpdatePromotionRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.application.service.promotion.PromotionService;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Testes de integração das APIs de promoções: contrato HTTP, RBAC do painel e
 * disponibilidade pública dos carrosséis da vitrine.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] PromotionControllers - Integration Tests")
class PromotionControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private PromotionService promotionService;

	@MockBean
	private ProductVariantService productVariantService;

	@Test
	@DisplayName("[CF01] Vitrine pública lista as promoções ordenadas")
	void listPublicPromotions_ShouldReturnOkWithoutAuth() throws Exception {
		when(promotionService.listPromotions(false)).thenReturn(List.of(buildPromotion(0)));

		mockMvc.perform(get("/api/home/promotions")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Promoção de Velas"))
				.andExpect(jsonPath("$[0].position").value(0));
	}

	@Test
	@DisplayName("[CF02] Vitrine pública abre a página de uma promoção pelo slug")
	void getPublicPromotionBySlug_ShouldReturnOkWithoutAuth() throws Exception {
		when(promotionService.getBySlugForStore("promocao-de-velas")).thenReturn(buildPromotion(0));

		mockMvc.perform(get("/api/home/promotions/promocao-de-velas")).andExpect(status().isOk())
				.andExpect(jsonPath("$.slug").value("promocao-de-velas"))
				.andExpect(jsonPath("$.items[0].title").value("Vela Vermelha"));
	}

	@Test
	@DisplayName("[CF03] Slug inexistente retorna 404 na vitrine")
	void getPublicPromotionBySlug_ShouldReturnNotFound() throws Exception {
		when(promotionService.getBySlugForStore("inexistente")).thenThrow(new NotFoundException("Não encontrada"));

		mockMvc.perform(get("/api/home/promotions/inexistente")).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF04] Admin lista todas as promoções, inclusive vazias")
	void listAdminPromotions_ShouldReturnOk() throws Exception {
		when(promotionService.listPromotions(true)).thenReturn(List.of(buildPromotion(0)));

		mockMvc.perform(get("/api/admin/promotions")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").exists());
	}

	@Test
	@DisplayName("[CF05] Painel exige autenticação")
	void listAdminPromotions_ShouldRequireAuthentication() throws Exception {
		mockMvc.perform(get("/api/admin/promotions")).andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	@DisplayName("[CF06] Cliente não acessa o painel de promoções")
	void listAdminPromotions_ShouldForbidCustomer() throws Exception {
		mockMvc.perform(get("/api/admin/promotions")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF07] Admin cria uma promoção com nome")
	void createPromotion_ShouldReturnCreated() throws Exception {
		when(promotionService.create(any(CreatePromotionRequest.class))).thenReturn(buildPromotion(0));

		mockMvc.perform(post("/api/admin/promotions").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("name", "Promoção de Velas"))))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Promoção de Velas"));

		verify(promotionService).create(new CreatePromotionRequest("Promoção de Velas"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF08] Nome em branco é rejeitado com 422")
	void createPromotion_ShouldRejectBlankName() throws Exception {
		mockMvc.perform(post("/api/admin/promotions").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("name", "  "))))
				.andExpect(status().isUnprocessableEntity());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF09] Admin renomeia uma promoção mantendo o slug")
	void renamePromotion_ShouldReturnOk() throws Exception {
		UUID promotionId = UUID.randomUUID();
		when(promotionService.rename(any(UUID.class), any(UpdatePromotionRequest.class))).thenReturn(buildPromotion(0));

		mockMvc.perform(put("/api/admin/promotions/" + promotionId).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("name", "Novo Nome"))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.slug").value("promocao-de-velas"));

		verify(promotionService).rename(promotionId, new UpdatePromotionRequest("Novo Nome"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF10] Admin exclui uma promoção e recebe 204")
	void deletePromotion_ShouldReturnNoContent() throws Exception {
		UUID promotionId = UUID.randomUUID();

		mockMvc.perform(delete("/api/admin/promotions/" + promotionId)).andExpect(status().isNoContent());

		verify(promotionService).delete(promotionId);
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF11] Admin reordena as promoções")
	void reorderPromotions_ShouldReturnOk() throws Exception {
		UUID firstId = UUID.randomUUID();
		UUID secondId = UUID.randomUUID();
		when(promotionService.reorder(any(ReorderPromotionsRequest.class)))
				.thenReturn(List.of(buildPromotion(0), buildPromotion(1)));

		mockMvc.perform(patch("/api/admin/promotions/reorder").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("promotionIds", List.of(firstId, secondId)))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));

		verify(promotionService).reorder(new ReorderPromotionsRequest(List.of(firstId, secondId)));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF12] Admin substitui os produtos de uma promoção")
	void replaceItems_ShouldReturnOk() throws Exception {
		UUID promotionId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		when(promotionService.replaceItems(any(UUID.class), any(List.class))).thenReturn(buildPromotion(0));

		mockMvc.perform(put("/api/admin/promotions/" + promotionId + "/items").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("variantIds", List.of(variantId)))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1));

		verify(promotionService).replaceItems(promotionId, List.of(variantId));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF13] Admin busca variantes candidatas usando o filtro existente")
	void listCandidates_ShouldReturnOk() throws Exception {
		when(productVariantService.searchAndFilterVariants(any(), any(), any(), any()))
				.thenReturn(Page.empty(PageRequest.of(0, 20)));

		mockMvc.perform(get("/api/admin/promotions/candidates").param("q", "vela"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
	}

	/**
	 * Constrói uma resposta de promoção para os cenários de API.
	 *
	 * @param position
	 *            Posição do carrossel.
	 * @return Resposta simulada.
	 */
	private PromotionResponse buildPromotion(int position) {
		PromotionItemResponse item = new PromotionItemResponse(UUID.randomUUID(), UUID.randomUUID(), "Vela Vermelha",
				"vela-vermelha", "SKU-1", "Vermelha", "P", BigDecimal.valueOf(49.90), null,
				"http://localhost:8000/api/local-media/exemplo.webp",
				List.of("http://localhost:8000/api/local-media/exemplo.webp"), List.of(), 10, Boolean.TRUE, 0);
		return new PromotionResponse(UUID.randomUUID(), "Promoção de Velas", "promocao-de-velas", position,
				List.of(item));
	}
}
