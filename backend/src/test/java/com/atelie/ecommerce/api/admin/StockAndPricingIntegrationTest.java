package com.atelie.ecommerce.api.admin;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.atelie.ecommerce.infrastructure.persistence.finance.JpaPricingRecipeRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaPricingSettingsRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaSalesChannelRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaStockItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaStockMovementRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaSupplyRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Testes de integração para insumos, fichas de precificação, taxas da empresa,
 * canais de venda e estoque avulso.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin", roles = {"ADMIN"})
class StockAndPricingIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JpaPricingRecipeRepository recipeRepository;

	@Autowired
	private JpaPricingSettingsRepository pricingSettingsRepository;

	@Autowired
	private JpaSalesChannelRepository salesChannelRepository;

	@Autowired
	private JpaSupplyRepository supplyRepository;

	@Autowired
	private JpaStockMovementRepository stockMovementRepository;

	@Autowired
	private JpaStockItemRepository stockItemRepository;

	/**
	 * Limpa as tabelas da Frente 4 antes de cada cenário, inclusive as taxas da
	 * empresa e os canais de venda, para que cada cenário comece com a
	 * configuração inicial da planilha.
	 */
	@BeforeEach
	void setUp() {
		recipeRepository.deleteAll();
		salesChannelRepository.deleteAll();
		pricingSettingsRepository.deleteAll();
		supplyRepository.deleteAll();
		stockMovementRepository.deleteAll();
		stockItemRepository.deleteAll();
	}

	@Test
	@DisplayName("Cria insumo, simula/salva ficha de precificação e impede exclusão de insumo em uso")
	void suppliesAndRecipes_ShouldCalculateSuggestedPriceAndGuardDeletion() throws Exception {
		MvcResult supplyResult = mockMvc.perform(post("/api/admin/finance/supplies")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"name", "Base Glicerinada",
						"packageQuantity", new BigDecimal("1000"),
						"unit", "GRAMA",
						"packagePrice", new BigDecimal("38.09"),
						"active", true))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.unitCost", is(0.0381)))
				.andReturn();

		JsonNode supplyJson = objectMapper.readTree(supplyResult.getResponse().getContentAsString());
		String supplyId = supplyJson.get("id").asText();

		Map<String, Object> recipePayload = Map.ofEntries(
				Map.entry("name", "Sabonete Teste"),
				Map.entry("marginPercent", new BigDecimal("0.50")),
				Map.entry("laborCost", new BigDecimal("1.00")),
				Map.entry("fixedCost", new BigDecimal("0.60")),
				Map.entry("packagingCost", new BigDecimal("1.20")),
				Map.entry("items", List.of(Map.of("supplyId", supplyId, "quantity", new BigDecimal("100")))));

		mockMvc.perform(post("/api/admin/finance/recipes/simulate")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(recipePayload)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.suppliesCost", is(3.81)))
				.andExpect(jsonPath("$.suggestedPrice", is(21.11)));

		mockMvc.perform(post("/api/admin/finance/recipes")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(recipePayload)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.suggestedPrice", is(21.11)));

		mockMvc.perform(delete("/api/admin/finance/supplies/" + supplyId).with(csrf()))
				.andExpect(status().isConflict());
	}

	@Test
	@DisplayName("Rejeita denominador inválido na simulação de preço sugerido com HTTP 400")
	void simulateRecipe_WithInvalidDenominator_ShouldReturn400() throws Exception {
		mockMvc.perform(put("/api/admin/finance/pricing-settings")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"defaultMarginPercent", new BigDecimal("0.90"),
						"taxPercent", new BigDecimal("0.10"),
						"siteCost", new BigDecimal("1.20"),
						"paymentFeePercent", new BigDecimal("0.05"),
						"lossPercent", BigDecimal.ZERO))))
				.andExpect(status().isOk());

		Map<String, Object> invalidPayload = Map.of(
				"name", "Margem Invalida",
				"marginPercent", new BigDecimal("0.90"),
				"items", List.of());

		mockMvc.perform(post("/api/admin/finance/recipes/simulate")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidPayload)))
				.andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("Cadastra, atualiza e exclui canal de venda com as taxas praticadas")
	void salesChannels_ShouldSupportCrudWithFees() throws Exception {
		Map<String, Object> channelPayload = Map.of(
				"name", "Mercado Livre",
				"active", true,
				"notes", "Comissão da plataforma",
				"fees", List.of(Map.of(
						"description", "Comissão",
						"feeType", "PERCENT",
						"percent", new BigDecimal("0.13"))));

		MvcResult createResult = mockMvc.perform(post("/api/admin/finance/sales-channels")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(channelPayload)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name", is("Mercado Livre")))
				.andExpect(jsonPath("$.active", is(true)))
				.andExpect(jsonPath("$.fees", hasSize(1)))
				.andExpect(jsonPath("$.fees[0].description", is("Comissão")))
				.andExpect(jsonPath("$.fees[0].percent", is(0.13)))
				.andExpect(jsonPath("$.totalPercentFees", is(0.13)))
				.andExpect(jsonPath("$.totalFixedFees", is(0)))
				.andReturn();

		String channelId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asText();

		mockMvc.perform(get("/api/admin/finance/sales-channels"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));

		mockMvc.perform(put("/api/admin/finance/sales-channels/" + channelId)
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"name", "Mercado Livre",
						"active", false,
						"fees", List.of(
								Map.of("description", "Comissão", "feeType", "PERCENT",
										"percent", new BigDecimal("0.13")),
								Map.of("description", "Taxa fixa", "feeType", "FIXED",
										"amount", new BigDecimal("1.50")))))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active", is(false)))
				.andExpect(jsonPath("$.fees", hasSize(2)))
				.andExpect(jsonPath("$.totalFixedFees", is(1.5)));

		mockMvc.perform(delete("/api/admin/finance/sales-channels/" + channelId).with(csrf()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/admin/finance/sales-channels"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	@DisplayName("Sugere preço de venda por canal considerando as taxas cadastradas")
	void simulateRecipe_WithActiveChannel_ShouldSuggestPricePerChannel() throws Exception {
		mockMvc.perform(post("/api/admin/finance/sales-channels")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"name", "Mercado Livre",
						"active", true,
						"fees", List.of(Map.of(
								"description", "Comissão",
								"feeType", "PERCENT",
								"percent", new BigDecimal("0.13")))))))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/admin/finance/recipes/simulate")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"name", "Sabonete Teste",
						"marginPercent", new BigDecimal("0.50"),
						"laborCost", new BigDecimal("1.00"),
						"fixedCost", new BigDecimal("0.60"),
						"packagingCost", new BigDecimal("1.20"),
						"items", List.of()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.suggestedPrice", is(10.81)))
				.andExpect(jsonPath("$.profit", is(5.41)))
				.andExpect(jsonPath("$.channelSuggestions", hasSize(1)))
				.andExpect(jsonPath("$.channelSuggestions[0].channelName", is("Mercado Livre")))
				.andExpect(jsonPath("$.channelSuggestions[0].suggestedPrice", is(12.71)))
				.andExpect(jsonPath("$.channelSuggestions[0].netRevenue", is(11.06)))
				.andExpect(jsonPath("$.channelSuggestions[0].profit", is(5.41)));
	}

	@Test
	@DisplayName("Lê e atualiza as taxas fixas da empresa usadas na precificação")
	void pricingSettings_ShouldExposeCompanyRates() throws Exception {
		mockMvc.perform(get("/api/admin/finance/pricing-settings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.defaultMarginPercent", is(0.50)))
				.andExpect(jsonPath("$.taxPercent", is(0.05)))
				.andExpect(jsonPath("$.siteCost", is(1.20)))
				.andExpect(jsonPath("$.paymentFeePercent", is(0.05)))
				.andExpect(jsonPath("$.lossPercent", is(0.03)));

		mockMvc.perform(put("/api/admin/finance/pricing-settings")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"defaultMarginPercent", new BigDecimal("0.40"),
						"taxPercent", new BigDecimal("0.06"),
						"siteCost", new BigDecimal("1.50"),
						"paymentFeePercent", new BigDecimal("0.04"),
						"lossPercent", new BigDecimal("0.02")))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.defaultMarginPercent", is(0.40)))
				.andExpect(jsonPath("$.taxPercent", is(0.06)))
				.andExpect(jsonPath("$.siteCost", is(1.50)));

		mockMvc.perform(get("/api/admin/finance/pricing-settings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.siteCost", is(1.50)));
	}

	@Test
	@DisplayName("Movimenta item avulso com entrada, saída, ajuste e rejeita saída acima do saldo")
	void stockItems_ShouldApplyInOutAdjustAndRejectInsufficientBalance() throws Exception {
		MvcResult itemResult = mockMvc.perform(post("/api/admin/finance/stock-items")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"name", "Vela Branca Base",
						"unit", "UNIDADE",
						"quantity", new BigDecimal("10"),
						"minimumQuantity", new BigDecimal("5")))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.lowStock", is(false)))
				.andReturn();

		String stockItemId = objectMapper.readTree(itemResult.getResponse().getContentAsString()).get("id").asText();

		mockMvc.perform(post("/api/admin/finance/stock-items/" + stockItemId + "/movements")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"movementType", "IN",
						"quantity", new BigDecimal("5"),
						"reason", "Compra fornecedor"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.quantity", is(15.0)))
				.andExpect(jsonPath("$.lowStock", is(false)));

		mockMvc.perform(post("/api/admin/finance/stock-items/" + stockItemId + "/movements")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"movementType", "OUT",
						"quantity", new BigDecimal("12"),
						"reason", "Uso em feira"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.quantity", is(3.0)))
				.andExpect(jsonPath("$.lowStock", is(true)));

		mockMvc.perform(post("/api/admin/finance/stock-items/" + stockItemId + "/movements")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"movementType", "OUT",
						"quantity", new BigDecimal("10"),
						"reason", "Saída maior que o saldo"))))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/admin/finance/stock-items/" + stockItemId + "/movements")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"movementType", "ADJUST",
						"quantity", new BigDecimal("20"),
						"reason", "Inventário físico"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.quantity", is(20.0)));

		mockMvc.perform(get("/api/admin/finance/stock-items/" + stockItemId + "/movements"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(4)));
	}

	@Test
	@WithMockUser(username = "customer", roles = {"CUSTOMER"})
	@DisplayName("Bloqueia usuário não ADMIN com HTTP 403 nos endpoints de estoque e precificação")
	void nonAdminUser_ShouldReceive403() throws Exception {
		mockMvc.perform(get("/api/admin/finance/supplies")).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/admin/finance/recipes")).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/admin/finance/stock-items")).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/admin/finance/sales-channels")).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/admin/finance/pricing-settings")).andExpect(status().isForbidden());
	}
}
