package com.atelie.ecommerce.api.outdoor;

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

import com.atelie.ecommerce.application.dto.outdoor.OutdoorBannerResponse;
import com.atelie.ecommerce.application.dto.outdoor.ReorderOutdoorBannersRequest;
import com.atelie.ecommerce.application.service.outdoor.OutdoorBannerService;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Testes de integração dos endpoints do outdoor: contrato HTTP e regras de
 * acesso (vitrine pública e painel restrito a administradores).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] OutdoorBannerController - Integration Tests")
class OutdoorBannerControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private OutdoorBannerService outdoorBannerService;

	@Test
	@DisplayName("[CF01] Vitrine pública lista o outdoor sem autenticação")
	void listPublicOutdoor_ShouldReturnOkWithoutAuth() throws Exception {
		when(outdoorBannerService.listForStore()).thenReturn(List.of(buildResponse(0)));

		mockMvc.perform(get("/api/home/outdoor")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].position").value(0))
				.andExpect(jsonPath("$[0].linkUrl").value("/blog/velas"));
	}

	@Test
	@DisplayName("[CF02] Painel exige autenticação")
	void listAdminOutdoor_ShouldRequireAuthentication() throws Exception {
		mockMvc.perform(get("/api/admin/outdoor/banners")).andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	@DisplayName("[SA01] Cliente não acessa o painel do outdoor")
	void listAdminOutdoor_ShouldForbidCustomer() throws Exception {
		mockMvc.perform(get("/api/admin/outdoor/banners")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF03] Admin lista os banners salvos")
	void listAdminOutdoor_ShouldReturnOk() throws Exception {
		when(outdoorBannerService.listForAdmin()).thenReturn(List.of(buildResponse(0)));

		mockMvc.perform(get("/api/admin/outdoor/banners")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].title").value("Velas"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF04] Admin cria um banner")
	void createBanner_ShouldReturnCreated() throws Exception {
		when(outdoorBannerService.create(any())).thenReturn(buildResponse(0));

		mockMvc.perform(post("/api/admin/outdoor/banners").contentType(MediaType.APPLICATION_JSON)
				.content(validPayload())).andExpect(status().isCreated()).andExpect(jsonPath("$.id").exists());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[FE01] Payload inválido é rejeitado")
	void createBanner_ShouldRejectInvalidPayload() throws Exception {
		mockMvc.perform(post("/api/admin/outdoor/banners").contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"\"}")).andExpect(status().isUnprocessableEntity());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF05] Admin edita um banner")
	void updateBanner_ShouldReturnOk() throws Exception {
		UUID bannerId = UUID.randomUUID();
		when(outdoorBannerService.update(any(), any())).thenReturn(buildResponse(0));

		mockMvc.perform(put("/api/admin/outdoor/banners/" + bannerId).contentType(MediaType.APPLICATION_JSON)
				.content(validPayload())).andExpect(status().isOk()).andExpect(jsonPath("$.id").exists());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF06] Admin exclui um banner")
	void deleteBanner_ShouldReturnNoContent() throws Exception {
		UUID bannerId = UUID.randomUUID();

		mockMvc.perform(delete("/api/admin/outdoor/banners/" + bannerId)).andExpect(status().isNoContent());

		verify(outdoorBannerService).delete(bannerId);
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF07] Admin reordena os banners")
	void reorderBanners_ShouldReturnOk() throws Exception {
		UUID bannerId = UUID.randomUUID();
		when(outdoorBannerService.reorder(any())).thenReturn(List.of(buildResponse(0)));
		String payload = objectMapper.writeValueAsString(new ReorderOutdoorBannersRequest(List.of(bannerId)));

		mockMvc.perform(patch("/api/admin/outdoor/banners/reorder").contentType(MediaType.APPLICATION_JSON)
				.content(payload)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
	}

	/**
	 * Monta uma resposta de banner para os cenários.
	 *
	 * @param position
	 *            Posição do banner.
	 * @return Resposta simulada.
	 */
	private OutdoorBannerResponse buildResponse(int position) {
		return new OutdoorBannerResponse(UUID.randomUUID(), "Velas", "Velas artesanais", "desktop.png", "mobile.png",
				"CUSTOM_URL", "/blog/velas", false, position);
	}

	/**
	 * Monta um payload válido de criação/edição.
	 *
	 * @return JSON do banner.
	 */
	private String validPayload() {
		return "{\"title\":\"Velas\",\"altText\":\"Velas artesanais\",\"imageDesktopUrl\":\"desktop.png\","
				+ "\"imageMobileUrl\":\"mobile.png\",\"linkType\":\"CUSTOM_URL\",\"customUrl\":\"/blog/velas\"}";
	}
}
