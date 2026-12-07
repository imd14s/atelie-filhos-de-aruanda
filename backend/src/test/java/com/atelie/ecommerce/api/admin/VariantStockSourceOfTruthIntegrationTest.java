package com.atelie.ecommerce.api.admin;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaManualSaleRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaSalesOriginRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SalesOriginEntity;
import com.atelie.ecommerce.infrastructure.persistence.inventory.jpa.JpaInventoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Garante que o saldo exibido da variante é a mesma fonte usada na baixa de
 * estoque e que toda alteração de saldo feita pelo painel gera movimentação.
 *
 * <p>
 * Reproduz o incidente de produção em que uma variante exibia 12 unidades,
 * mas a venda manual de 1 unidade era recusada porque a baixa validava pela
 * soma do histórico de movimentações (vazio para variantes cadastradas ou
 * editadas pelo painel).
 * </p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin", roles = {"ADMIN"})
class VariantStockSourceOfTruthIntegrationTest {

	private static final ZoneId SAO_PAULO_ZONE = ZoneId.of("America/Sao_Paulo");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private InventoryService inventoryService;

	@Autowired
	private JpaManualSaleRepository manualSaleRepository;

	@Autowired
	private JpaSalesOriginRepository salesOriginRepository;

	@Autowired
	private JpaInventoryRepository inventoryRepository;

	@Autowired
	private JpaOrderRepository orderRepository;

	@Autowired
	private JpaProductRepository productRepository;

	@Autowired
	private JpaProductVariantRepository variantRepository;

	private SalesOriginEntity saleOrigin;

	private ProductEntity product;

	/**
	 * Limpa os dados envolvidos e cria a origem e o produto base dos cenários.
	 */
	@BeforeEach
	void setUp() {
		manualSaleRepository.deleteAll();
		salesOriginRepository.deleteAll();
		orderRepository.deleteAll();
		inventoryRepository.deleteAll();
		variantRepository.deleteAll();
		productRepository.deleteAll();

		SalesOriginEntity origin = new SalesOriginEntity();
		origin.setOriginId(UUID.randomUUID());
		origin.setName("FEIRA");
		origin.setActive(true);
		saleOrigin = salesOriginRepository.save(origin);

		ProductEntity newProduct = new ProductEntity();
		newProduct.setId(UUID.randomUUID());
		newProduct.setTitle("Guia de proteção");
		newProduct.setPrice(new BigDecimal("40.00"));
		newProduct.setActive(true);
		product = productRepository.save(newProduct);
	}

	@Test
	@DisplayName("Variante com saldo e sem histórico (dado legado) aceita venda de 1 un")
	void legacyVariantWithoutMovements_ShouldAllowSale() throws Exception {
		ProductVariantEntity variant = new ProductVariantEntity();
		variant.setId(UUID.randomUUID());
		variant.setProduct(product);
		variant.setSku("SKU-LEGADO-" + UUID.randomUUID().toString().substring(0, 6));
		variant.setTitle("Guia legado");
		variant.setPrice(new BigDecimal("40.00"));
		variant.setStock(12);
		variant.setActive(true);
		variant = variantRepository.save(variant);

		postSale(variant.getId(), 1).andExpect(status().isCreated()).andExpect(jsonPath("$.stockApplied", is(true)));

		assertEqualsInt(11, inventoryService.getStock(variant.getId()));
	}

	@Test
	@DisplayName("Variante criada pelo painel com estoque inicial gera entrada e aceita venda")
	void variantCreatedWithInitialStock_ShouldRecordMovementAndAllowSale() throws Exception {
		UUID variantId = createVariantViaApi(12);

		assertEqualsInt(12, inventoryService.getStock(variantId));
		assertEqualsInt(12, inventoryRepository.auditCalculatedStockByVariant(variantId));

		postSale(variantId, 1).andExpect(status().isCreated());

		assertEqualsInt(11, inventoryService.getStock(variantId));
		assertEqualsInt(11, inventoryRepository.auditCalculatedStockByVariant(variantId));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("quickEditScenarios")
	@DisplayName("Edição de estoque da variante gera movimentação e a venda respeita o novo saldo")
	void quickEditStock_ShouldRecordMovementAndDriveSales(QuickEditScenario scenario) throws Exception {
		UUID variantId = createVariantViaApi(scenario.initialStock());

		mockMvc.perform(patch("/api/products/{productId}/variants/{variantId}", product.getId(), variantId)
				.with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("stock", scenario.editedStock()))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.stock", is(scenario.editedStock())));

		assertEqualsInt(scenario.editedStock(), inventoryService.getStock(variantId));
		assertEqualsInt(scenario.editedStock(), inventoryRepository.auditCalculatedStockByVariant(variantId));

		int expectedStatus = scenario.saleQuantity() <= scenario.editedStock() ? 201 : 409;
		postSale(variantId, scenario.saleQuantity()).andExpect(status().is(expectedStatus));

		int expectedStock = expectedStatus == 201 ? scenario.editedStock() - scenario.saleQuantity()
				: scenario.editedStock();
		assertEqualsInt(expectedStock, inventoryService.getStock(variantId));
		assertEqualsInt(expectedStock, inventoryRepository.auditCalculatedStockByVariant(variantId));
	}

	@Test
	@DisplayName("Ajuste de estoque pela edição do produto gera movimentação equivalente")
	void productPatchStock_ShouldRecordMovement() throws Exception {
		UUID variantId = createVariantViaApi(12);

		Map<String, Object> variantChange = new LinkedHashMap<>();
		variantChange.put("id", variantId.toString());
		variantChange.put("stock", 15);
		mockMvc.perform(patch("/api/products/{productId}", product.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("variants", List.of(variantChange)))))
				.andExpect(status().isOk());

		assertEqualsInt(15, inventoryService.getStock(variantId));
		assertEqualsInt(15, inventoryRepository.auditCalculatedStockByVariant(variantId));

		postSale(variantId, 15).andExpect(status().isCreated());
		assertEqualsInt(0, inventoryService.getStock(variantId));
	}

	/**
	 * Cria uma variante pelo mesmo endpoint usado em "Adicionar variante".
	 *
	 * @param initialStock estoque inicial informado no formulário
	 * @return identificador da variante criada
	 * @throws Exception quando a chamada falha
	 */
	private UUID createVariantViaApi(int initialStock) throws Exception {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("price", new BigDecimal("40.00"));
		payload.put("initialStock", initialStock);
		payload.put("title", "Guia de proteção");
		payload.put("color", "Branco");

		MvcResult result = mockMvc
				.perform(post("/api/products/{productId}/variants", product.getId()).with(csrf())
						.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(payload)))
				.andExpect(status().isOk()).andReturn();
		return UUID.fromString(
				objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText());
	}

	/**
	 * Registra uma venda manual com baixa de estoque da variante.
	 *
	 * @param variantId variante vendida
	 * @param quantity  quantidade vendida
	 * @return ações da resposta para encadear verificações
	 * @throws Exception quando a chamada falha
	 */
	private ResultActions postSale(UUID variantId, int quantity)
			throws Exception {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("saleDate", LocalDate.now(SAO_PAULO_ZONE).toString());
		payload.put("quantity", quantity);
		payload.put("productTitle", "Guia de proteção");
		payload.put("unitPrice", new BigDecimal("40.00"));
		payload.put("originId", saleOrigin.getOriginId().toString());
		payload.put("unitCost", new BigDecimal("10.00"));
		payload.put("paymentMethod", "CASH");
		payload.put("variantId", variantId.toString());
		payload.put("affectsStock", true);
		return mockMvc.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload)));
	}

	/**
	 * Compara dois inteiros.
	 *
	 * @param expected valor esperado
	 * @param actual   valor recebido
	 */
	private void assertEqualsInt(int expected, int actual) {
		if (expected != actual) {
			throw new AssertionError("Esperado " + expected + " mas foi " + actual);
		}
	}

	/**
	 * Cenário de edição rápida de estoque seguida de venda.
	 *
	 * @param id           identificador do cenário
	 * @param description  descrição legível
	 * @param initialStock estoque informado na criação
	 * @param editedStock  estoque informado na edição
	 * @param saleQuantity quantidade da venda após a edição
	 */
	record QuickEditScenario(String id, String description, int initialStock, int editedStock, int saleQuantity) {
		@Override
		public String toString() {
			return id;
		}
	}

	/**
	 * Cenários de edição rápida: redução, aumento, zeragem e venda acima do saldo.
	 *
	 * @return fluxo de cenários
	 */
	static Stream<QuickEditScenario> quickEditScenarios() {
		return Stream.of(new QuickEditScenario("QE1", "reduz 12→5 e vende 5", 12, 5, 5),
				new QuickEditScenario("QE2", "reduz 12→5 e tenta vender 6", 12, 5, 6),
				new QuickEditScenario("QE3", "aumenta 0→12 e vende 1", 0, 12, 1),
				new QuickEditScenario("QE4", "aumenta 3→8 e vende 8", 3, 8, 8),
				new QuickEditScenario("QE5", "zera 4→0 e tenta vender 1", 4, 0, 1));
	}
}
