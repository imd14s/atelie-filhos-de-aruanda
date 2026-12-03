package com.atelie.ecommerce.api.admin;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaStockItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaStockMovementRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaSupplyRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Testes de integração para insumos, fichas de precificação e estoque avulso.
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
	private JpaSupplyRepository supplyRepository;

	@Autowired
	private JpaStockMovementRepository stockMovementRepository;

	@Autowired
	private JpaStockItemRepository stockItemRepository;

	/**
	 * Limpa as tabelas da Frente 4 antes de cada cenário.
	 */
	@BeforeEach
	void setUp() {
		recipeRepository.deleteAll();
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
				Map.entry("siteCost", new BigDecimal("1.20")),
				Map.entry("taxPercent", new BigDecimal("0.05")),
				Map.entry("platformFeePercent", new BigDecimal("0.05")),
				Map.entry("lossPercent", new BigDecimal("0.03")),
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
		Map<String, Object> invalidPayload = Map.of(
				"name", "Margem Invalida",
				"marginPercent", new BigDecimal("0.90"),
				"taxPercent", new BigDecimal("0.10"),
				"platformFeePercent", new BigDecimal("0.05"),
				"lossPercent", BigDecimal.ZERO,
				"items", List.of());

		mockMvc.perform(post("/api/admin/finance/recipes/simulate")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidPayload)))
				.andExpect(status().isBadRequest());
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
	}
}
