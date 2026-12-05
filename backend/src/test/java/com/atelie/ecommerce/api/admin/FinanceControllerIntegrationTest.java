package com.atelie.ecommerce.api.admin;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.LinkedHashMap;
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

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaExpenseRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaFinanceSettingsRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaManualSaleRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaSalesOriginRepository;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SalesOriginEntity;
import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;
import com.atelie.ecommerce.infrastructure.persistence.inventory.jpa.JpaInventoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Testes de integração do controle financeiro.
 *
 * <p>
 * Cobrem cálculo de VGV/lucro, baixa e devolução de estoque, validação de
 * entrada, consolidação do resumo (site + manual), filtros de período, regras
 * de origem e controle de acesso. Todos os cenários usam o banco H2 do perfil
 * de teste.
 * </p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin", roles = {"ADMIN"})
class FinanceControllerIntegrationTest {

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
	private JpaExpenseRepository expenseRepository;

	@Autowired
	private JpaSalesOriginRepository salesOriginRepository;

	@Autowired
	private JpaFinanceSettingsRepository financeSettingsRepository;

	@Autowired
	private JpaInventoryRepository inventoryRepository;

	@Autowired
	private JpaOrderRepository orderRepository;

	@Autowired
	private JpaProductRepository productRepository;

	@Autowired
	private JpaProductVariantRepository variantRepository;

	private SalesOriginEntity feiraOrigin;

	/**
	 * Limpa os dados financeiros e recria a origem padrão usada nos cenários.
	 */
	@BeforeEach
	void setUp() {
		manualSaleRepository.deleteAll();
		expenseRepository.deleteAll();
		salesOriginRepository.deleteAll();
		financeSettingsRepository.deleteAll();
		orderRepository.deleteAll();
		inventoryRepository.deleteAll();
		variantRepository.deleteAll();
		productRepository.deleteAll();

		SalesOriginEntity origin = new SalesOriginEntity();
		origin.setOriginId(UUID.randomUUID());
		origin.setName("FEIRA");
		origin.setActive(true);
		feiraOrigin = salesOriginRepository.save(origin);
	}

	@Test
	@DisplayName("Registrar venda manual calcula VGV e lucro no servidor")
	void createSale_ShouldCalculateGrossValueAndProfit() throws Exception {
		Map<String, Object> payload = salePayload(new BigDecimal("50.00"), 2, new BigDecimal("0.5000"));
		payload.put("productTitle", "Vela ritualística");

		mockMvc.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload))).andExpect(status().isCreated())
				.andExpect(jsonPath("$.grossValue", is(100.0))).andExpect(jsonPath("$.estimatedProfit", is(50.0)))
				.andExpect(jsonPath("$.originName", is("FEIRA"))).andExpect(jsonPath("$.affectsStock", is(false)));
	}

	@ParameterizedTest
	@MethodSource("invalidSaleScenarios")
	@DisplayName("DDT: venda manual rejeita dados inválidos")
	void createSale_ShouldRejectInvalidPayload(InvalidSaleScenario scenario) throws Exception {
		Map<String, Object> payload = salePayload(new BigDecimal("50.00"), 1, new BigDecimal("0.5000"));
		scenario.applyTo(payload);

		// O GlobalExceptionHandler do projeto responde 422 para falhas de Bean
		// Validation; o contrato é único para todos os recursos.
		mockMvc.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload))).andExpect(status().isUnprocessableEntity());
	}

	@Test
	@DisplayName("Venda com baixa de estoque reduz o saldo e exclusão devolve")
	void createAndDeleteSale_ShouldMoveStock() throws Exception {
		ProductVariantEntity variant = createVariantWithStock(10);
		Map<String, Object> payload = salePayload(new BigDecimal("30.00"), 3, new BigDecimal("0.2000"));
		payload.put("variantId", variant.getId().toString());
		payload.put("affectsStock", true);

		MvcResult result = mockMvc
				.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(payload)))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.stockApplied", is(true))).andReturn();

		assertEqualsInt(7, inventoryService.getStock(variant.getId()));

		String saleId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
		mockMvc.perform(delete("/api/admin/finance/sales/{id}", saleId).with(csrf())).andExpect(status().isNoContent());

		assertEqualsInt(10, inventoryService.getStock(variant.getId()));
	}

	@Test
	@DisplayName("Venda com estoque insuficiente retorna 409 e não persiste")
	void createSale_WithInsufficientStock_ShouldReturnConflict() throws Exception {
		ProductVariantEntity variant = createVariantWithStock(2);
		Map<String, Object> payload = salePayload(new BigDecimal("30.00"), 5, new BigDecimal("0.2000"));
		payload.put("variantId", variant.getId().toString());
		payload.put("affectsStock", true);

		mockMvc.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload))).andExpect(status().isConflict());

		assertEqualsInt(0, (int) manualSaleRepository.count());
		assertEqualsInt(2, inventoryService.getStock(variant.getId()));
	}

	@Test
	@DisplayName("Venda sem baixa de estoque não gera movimentação")
	void createSale_WithoutStockImpact_ShouldKeepStock() throws Exception {
		ProductVariantEntity variant = createVariantWithStock(10);
		Map<String, Object> payload = salePayload(new BigDecimal("30.00"), 4, new BigDecimal("0.2000"));
		payload.put("variantId", variant.getId().toString());
		payload.put("affectsStock", false);

		mockMvc.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload))).andExpect(status().isCreated())
				.andExpect(jsonPath("$.stockApplied", is(false)));

		assertEqualsInt(10, inventoryService.getStock(variant.getId()));
	}

	@Test
	@DisplayName("Resumo soma site + manual e desconta despesas")
	void summary_ShouldCombineSiteAndManualSales() throws Exception {
		updateSiteMargin(new BigDecimal("0.5000"));

		Map<String, Object> salePayload = salePayload(new BigDecimal("100.00"), 1, new BigDecimal("0.5000"));
		salePayload.put("productTitle", "Sabonete");
		mockMvc.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(salePayload))).andExpect(status().isCreated());

		createOrder(OrderStatus.PAID, new BigDecimal("200.00"), OffsetDateTime.now(SAO_PAULO_ZONE).withHour(12));

		Map<String, Object> expense = expensePayload(new BigDecimal("30.00"));
		mockMvc.perform(post("/api/admin/finance/expenses").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(expense))).andExpect(status().isCreated());

		mockMvc.perform(get("/api/admin/finance/summary").param("period", "30d"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.periodTotals.grossValueSite", is(200.0)))
				.andExpect(jsonPath("$.periodTotals.grossValueManual", is(100.0)))
				.andExpect(jsonPath("$.periodTotals.grossValueTotal", is(300.0)))
				.andExpect(jsonPath("$.periodTotals.profitManual", is(50.0)))
				.andExpect(jsonPath("$.periodTotals.profitSite", is(100.0)))
				.andExpect(jsonPath("$.periodTotals.expenses", is(30.0)))
				.andExpect(jsonPath("$.periodTotals.result", is(120.0)))
				.andExpect(jsonPath("$.today.grossValue", is(300.0)))
				.andExpect(jsonPath("$.month.grossValue", is(300.0)))
				.andExpect(jsonPath("$.origins[*].name", hasItem("SITE")))
				.andExpect(jsonPath("$.origins[*].name", hasItem("FEIRA")));
	}

	@Test
	@DisplayName("Resumo recorta KPIs, série, canais e produtos pela origem")
	void summary_WhenFilteringByOrigin_ShouldRecortarTodosOsIndicadores() throws Exception {
		updateSiteMargin(new BigDecimal("0.5000"));

		Map<String, Object> salePayload = salePayload(new BigDecimal("100.00"), 1, new BigDecimal("0.5000"));
		salePayload.put("productTitle", "Sabonete");
		mockMvc.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(salePayload))).andExpect(status().isCreated());

		createOrder(OrderStatus.PAID, new BigDecimal("200.00"), OffsetDateTime.now(SAO_PAULO_ZONE).withHour(12));

		Map<String, Object> expense = expensePayload(new BigDecimal("30.00"));
		mockMvc.perform(post("/api/admin/finance/expenses").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(expense))).andExpect(status().isCreated());

		mockMvc.perform(get("/api/admin/finance/summary").param("period", "30d")
				.param("originId", feiraOrigin.getOriginId().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.periodTotals.grossValueSite", is(0.0)))
				.andExpect(jsonPath("$.periodTotals.grossValueManual", is(100.0)))
				.andExpect(jsonPath("$.periodTotals.grossValueTotal", is(100.0)))
				.andExpect(jsonPath("$.periodTotals.profitManual", is(50.0)))
				.andExpect(jsonPath("$.periodTotals.profitSite", is(0.0)))
				.andExpect(jsonPath("$.periodTotals.expenses", is(30.0)))
				.andExpect(jsonPath("$.periodTotals.result", is(20.0)))
				.andExpect(jsonPath("$.today.grossValue", is(100.0)))
				.andExpect(jsonPath("$.month.grossValue", is(100.0)))
				.andExpect(jsonPath("$.origins.length()", is(1)))
				.andExpect(jsonPath("$.origins[0].name", is("FEIRA")))
				.andExpect(jsonPath("$.topProducts.length()", is(1)))
				.andExpect(jsonPath("$.topProducts[0].title", is("Sabonete")))
				.andExpect(jsonPath("$.dailySeries[*].site", everyItem(is(0.0))))
				.andExpect(jsonPath("$.dailySeries[*].manual", hasItem(100.0)));
	}

	@Test
	@DisplayName("Filtro pela origem SITE preserva o VGV dos pedidos pagos")
	void summary_WhenFilteringBySiteOrigin_ShouldKeepSiteSales() throws Exception {
		updateSiteMargin(new BigDecimal("0.5000"));

		SalesOriginEntity siteOrigin = new SalesOriginEntity();
		siteOrigin.setOriginId(UUID.randomUUID());
		siteOrigin.setName("SITE");
		siteOrigin.setActive(true);
		siteOrigin = salesOriginRepository.save(siteOrigin);

		Map<String, Object> salePayload = salePayload(new BigDecimal("100.00"), 1, new BigDecimal("0.5000"));
		salePayload.put("productTitle", "Sabonete");
		mockMvc.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(salePayload))).andExpect(status().isCreated());

		createOrder(OrderStatus.PAID, new BigDecimal("200.00"), OffsetDateTime.now(SAO_PAULO_ZONE).withHour(12));

		Map<String, Object> expense = expensePayload(new BigDecimal("30.00"));
		expense.put("originId", siteOrigin.getOriginId().toString());
		mockMvc.perform(post("/api/admin/finance/expenses").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(expense))).andExpect(status().isCreated());

		mockMvc.perform(get("/api/admin/finance/summary").param("period", "30d")
				.param("originId", siteOrigin.getOriginId().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.periodTotals.grossValueSite", is(200.0)))
				.andExpect(jsonPath("$.periodTotals.grossValueManual", is(0.0)))
				.andExpect(jsonPath("$.periodTotals.grossValueTotal", is(200.0)))
				.andExpect(jsonPath("$.periodTotals.profitSite", is(100.0)))
				.andExpect(jsonPath("$.periodTotals.expenses", is(30.0)))
				.andExpect(jsonPath("$.periodTotals.result", is(70.0)))
				.andExpect(jsonPath("$.origins.length()", is(1)))
				.andExpect(jsonPath("$.origins[0].name", is("SITE")))
				.andExpect(jsonPath("$.topProducts.length()", is(0)));
	}

	@Test
	@DisplayName("Resumo usa a virada de dia de São Paulo")
	void summary_ShouldUseSaoPauloDayBoundary() throws Exception {
		LocalDate today = LocalDate.now(SAO_PAULO_ZONE);
		createOrder(OrderStatus.PAID, new BigDecimal("50.00"), today.atTime(0, 15).atZone(SAO_PAULO_ZONE)
				.toOffsetDateTime());
		createOrder(OrderStatus.PAID, new BigDecimal("70.00"), today.atTime(23, 45).atZone(SAO_PAULO_ZONE)
				.toOffsetDateTime());
		createOrder(OrderStatus.PAID, new BigDecimal("90.00"), today.minusDays(1).atTime(23, 59, 59)
				.atZone(SAO_PAULO_ZONE).toOffsetDateTime());

		MvcResult result = mockMvc.perform(get("/api/admin/finance/summary").param("period", "7d"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.today.grossValue", is(120.0))).andReturn();

		JsonNode dailySeries = objectMapper.readTree(result.getResponse().getContentAsString()).get("dailySeries");
		BigDecimal todaySite = findSiteValueFor(dailySeries, today);
		assertMoney("120.00", todaySite);
	}

	@Test
	@DisplayName("Filtro de período limita o VGV manual carregado")
	void summary_ShouldRespectPeriodWindows() throws Exception {
		LocalDate today = LocalDate.now(SAO_PAULO_ZONE);
		createSaleViaApi(today, new BigDecimal("10.00"), "Hoje");
		createSaleViaApi(today.minusDays(6), new BigDecimal("10.00"), "Sete dias");
		createSaleViaApi(today.minusDays(10), new BigDecimal("10.00"), "Trinta dias");
		createSaleViaApi(today.minusDays(40), new BigDecimal("10.00"), "Noventa dias");

		mockMvc.perform(get("/api/admin/finance/summary").param("period", "7d")).andExpect(status().isOk())
				.andExpect(jsonPath("$.period", is("7d")))
				.andExpect(jsonPath("$.periodTotals.grossValueManual", is(20.0)));
		mockMvc.perform(get("/api/admin/finance/summary").param("period", "30d")).andExpect(status().isOk())
				.andExpect(jsonPath("$.period", is("30d")))
				.andExpect(jsonPath("$.periodTotals.grossValueManual", is(30.0)));
		mockMvc.perform(get("/api/admin/finance/summary").param("period", "90d")).andExpect(status().isOk())
				.andExpect(jsonPath("$.period", is("90d")))
				.andExpect(jsonPath("$.periodTotals.grossValueManual", is(40.0)));
	}

	@Test
	@DisplayName("Período desconhecido retorna 422")
	void summary_WithInvalidPeriod_ShouldReturnUnprocessable() throws Exception {
		mockMvc.perform(get("/api/admin/finance/summary").param("period", "15d"))
				.andExpect(status().isUnprocessableEntity());
	}

	@Test
	@DisplayName("Origem em uso não pode ser excluída")
	void deleteOrigin_WhenInUse_ShouldReturnConflict() throws Exception {
		createSaleViaApi(LocalDate.now(SAO_PAULO_ZONE), new BigDecimal("10.00"), "Produto");

		mockMvc.perform(delete("/api/admin/finance/origins/{id}", feiraOrigin.getOriginId()).with(csrf()))
				.andExpect(status().isConflict());
	}

	@Test
	@DisplayName("Origem duplicada retorna 409 e origem livre é excluída")
	void origins_ShouldValidateDuplicatesAndDeletion() throws Exception {
		mockMvc.perform(post("/api/admin/finance/origins").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"feira\"}")).andExpect(status().isConflict());

		MvcResult created = mockMvc
				.perform(post("/api/admin/finance/origins").with(csrf()).contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Instagram\"}"))
				.andExpect(status().isCreated()).andReturn();

		String originId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();
		mockMvc.perform(delete("/api/admin/finance/origins/{id}", originId).with(csrf()))
				.andExpect(status().isNoContent());
	}

	@Test
	@DisplayName("Margem do site acima de 100% é rejeitada")
	void settings_ShouldRejectMarginAboveOne() throws Exception {
		mockMvc.perform(put("/api/admin/finance/settings").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"siteMarginPercent\":1.5}")).andExpect(status().isUnprocessableEntity());
	}

	@Test
	@WithMockUser(username = "cliente", roles = {"CUSTOMER"})
	@DisplayName("Usuário sem papel ADMIN recebe 403")
	void summary_WithoutAdminRole_ShouldReturnForbidden() throws Exception {
		mockMvc.perform(get("/api/admin/finance/summary")).andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("Listagem filtra vendas por texto do produto")
	void listSales_ShouldFilterByQuery() throws Exception {
		createSaleViaApi(LocalDate.now(SAO_PAULO_ZONE), new BigDecimal("10.00"), "Sabonete de lavanda");
		createSaleViaApi(LocalDate.now(SAO_PAULO_ZONE), new BigDecimal("10.00"), "Vela branca");

		mockMvc.perform(get("/api/admin/finance/sales").param("q", "sabonete"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.content.length()", is(1)))
				.andExpect(jsonPath("$.content[0].productTitle", containsString("Sabonete")));
	}

	/**
	 * Cria uma variante com saldo inicial e registra a entrada de estoque.
	 *
	 * @param stockQuantity saldo inicial desejado
	 * @return variante persistida
	 */
	private ProductVariantEntity createVariantWithStock(int stockQuantity) {
		ProductEntity product = new ProductEntity();
		product.setId(UUID.randomUUID());
		product.setTitle("Produto financeiro");
		product.setPrice(new BigDecimal("100.00"));
		product.setActive(true);
		product = productRepository.save(product);

		ProductVariantEntity variant = new ProductVariantEntity();
		variant.setId(UUID.randomUUID());
		variant.setProduct(product);
		variant.setSku("SKU-FIN-" + UUID.randomUUID().toString().substring(0, 8));
		variant.setTitle("Produto financeiro");
		variant.setPrice(new BigDecimal("100.00"));
		variant.setStock(stockQuantity);
		variant.setActive(true);
		variant = variantRepository.save(variant);

		InventoryMovementEntity entry = new InventoryMovementEntity();
		entry.setVariantId(variant.getId());
		entry.setType(MovementType.IN);
		entry.setQuantity(stockQuantity);
		entry.setProduct(product);
		entry.setReason("Initial");
		inventoryRepository.save(entry);
		inventoryRepository.flush();
		return variant;
	}

	/**
	 * Monta o corpo padrão de uma venda manual.
	 *
	 * @param unitPrice     preço unitário
	 * @param quantity      quantidade vendida
	 * @param marginPercent margem em fração
	 * @return corpo pronto para envio, ainda mutável
	 */
	private Map<String, Object> salePayload(BigDecimal unitPrice, int quantity, BigDecimal marginPercent) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("saleDate", LocalDate.now(SAO_PAULO_ZONE).toString());
		payload.put("quantity", quantity);
		payload.put("productTitle", "Produto externo");
		payload.put("unitPrice", unitPrice);
		payload.put("originId", feiraOrigin.getOriginId().toString());
		payload.put("marginPercent", marginPercent);
		payload.put("affectsStock", false);
		return payload;
	}

	/**
	 * Monta o corpo padrão de uma despesa.
	 *
	 * @param amount valor da despesa
	 * @return corpo pronto para envio
	 */
	private Map<String, Object> expensePayload(BigDecimal amount) {
		Map<String, Object> payload = new HashMap<>();
		payload.put("expenseDate", LocalDate.now(SAO_PAULO_ZONE).toString());
		payload.put("reason", "Insumos");
		payload.put("originId", feiraOrigin.getOriginId().toString());
		payload.put("amount", amount);
		return payload;
	}

	/**
	 * Registra uma venda manual via API.
	 *
	 * @param saleDate data da venda
	 * @param unitPrice preço unitário
	 * @param title    título do produto
	 * @throws Exception quando a chamada falha
	 */
	private void createSaleViaApi(LocalDate saleDate, BigDecimal unitPrice, String title) throws Exception {
		Map<String, Object> payload = salePayload(unitPrice, 1, new BigDecimal("0.5000"));
		payload.put("saleDate", saleDate.toString());
		payload.put("productTitle", title);
		mockMvc.perform(post("/api/admin/finance/sales").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload))).andExpect(status().isCreated());
	}

	/**
	 * Cria um pedido do site com status e data informados.
	 *
	 * @param orderStatus status do pedido
	 * @param totalAmount valor total
	 * @param createdAt   instante de criação
	 */
	private void createOrder(OrderStatus orderStatus, BigDecimal totalAmount, OffsetDateTime createdAt) {
		OrderEntity order = new OrderEntity();
		order.setId(UUID.randomUUID());
		order.setCustomerName("Cliente Teste");
		order.setCustomerEmail("cliente@teste.com");
		order.setStatus(orderStatus);
		order.setTotalAmount(totalAmount);
		order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8));
		order.setCreatedAt(createdAt);
		orderRepository.save(order);
	}

	/**
	 * Atualiza a margem do site via API.
	 *
	 * @param marginPercent margem em fração
	 * @throws Exception quando a chamada falha
	 */
	private void updateSiteMargin(BigDecimal marginPercent) throws Exception {
		mockMvc.perform(put("/api/admin/finance/settings").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"siteMarginPercent\":" + marginPercent.toPlainString() + "}"))
				.andExpect(status().isOk());
	}

	/**
	 * Localiza o valor de site de um dia na série diária.
	 *
	 * @param dailySeries série retornada pela API
	 * @param targetDate  dia procurado
	 * @return valor de site do dia ou nulo quando ausente
	 */
	private BigDecimal findSiteValueFor(JsonNode dailySeries, LocalDate targetDate) {
		for (JsonNode point : dailySeries) {
			if (targetDate.toString().equals(point.get("date").asText())) {
				return point.get("site").decimalValue();
			}
		}
		return null;
	}

	/**
	 * Compara dois valores monetários com duas casas.
	 *
	 * @param expected valor esperado em texto
	 * @param actual   valor recebido
	 */
	private void assertMoney(String expected, BigDecimal actual) {
		if (actual == null) {
			throw new AssertionError("Valor monetário não encontrado na resposta");
		}
		if (new BigDecimal(expected).compareTo(actual) != 0) {
			throw new AssertionError("Esperado " + expected + " mas foi " + actual);
		}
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
	 * Cenário de payload inválido de venda manual.
	 *
	 * @param id          identificador do cenário
	 * @param description descrição legível
	 */
	record InvalidSaleScenario(String id, String description) {

		/**
		 * Aplica a alteração inválida no corpo da requisição.
		 *
		 * @param payload corpo base da venda
		 */
		void applyTo(Map<String, Object> payload) {
			switch (id) {
				case "V1" -> payload.put("marginPercent", new BigDecimal("1.1000"));
				case "V2" -> payload.put("marginPercent", new BigDecimal("-0.1000"));
				case "V3" -> payload.put("quantity", 0);
				case "V4" -> payload.put("quantity", -2);
				case "V5" -> payload.put("unitPrice", new BigDecimal("-1.00"));
				case "V6" -> payload.put("saleDate", LocalDate.now(SAO_PAULO_ZONE).plusDays(1).toString());
				case "V7" -> payload.put("productTitle", "   ");
				case "V8" -> payload.remove("originId");
				default -> throw new IllegalStateException("Cenário desconhecido: " + id);
			}
		}
	}

	static Stream<InvalidSaleScenario> invalidSaleScenarios() {
		return Stream.of(new InvalidSaleScenario("V1", "margem acima de 100%"),
				new InvalidSaleScenario("V2", "margem negativa"), new InvalidSaleScenario("V3", "quantidade zero"),
				new InvalidSaleScenario("V4", "quantidade negativa"), new InvalidSaleScenario("V5", "valor negativo"),
				new InvalidSaleScenario("V6", "data futura"), new InvalidSaleScenario("V7", "título em branco"),
				new InvalidSaleScenario("V8", "origem ausente"));
	}
}
