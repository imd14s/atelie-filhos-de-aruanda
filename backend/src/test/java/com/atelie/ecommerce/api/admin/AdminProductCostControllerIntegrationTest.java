package com.atelie.ecommerce.api.admin;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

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

import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.finance.JpaProductCostRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

/**
 * Integração dos endpoints de custo dos produtos: cadastro em histórico, lucro
 * no preço atual, filtro "sem custo", validação e acesso só de ADMIN. O preço do
 * produto nunca muda.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin", roles = {"ADMIN"})
class AdminProductCostControllerIntegrationTest {

	private static final String BASE_URL = "/api/admin/finance/product-costs";

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private JpaProductCostRepository productCostRepository;
	@Autowired
	private JpaProductRepository productRepository;
	@Autowired
	private JpaProductVariantRepository variantRepository;
	@Autowired
	private JpaOrderRepository orderRepository;

	private ProductVariantEntity variant;

	/**
	 * Cria um produto de R$ 100,00 sem custo.
	 */
	@BeforeEach
	void setUp() {
		productCostRepository.deleteAll();
		orderRepository.deleteAll();
		ProductEntity product = new ProductEntity();
		product.setId(UUID.randomUUID());
		product.setTitle("Guia de revenda");
		product.setPrice(new BigDecimal("100.00"));
		product.setActive(true);
		product = productRepository.save(product);

		ProductVariantEntity entity = new ProductVariantEntity();
		entity.setId(UUID.randomUUID());
		entity.setProduct(product);
		entity.setSku("SKU-COST-" + UUID.randomUUID().toString().substring(0, 8));
		entity.setTitle("Guia de revenda");
		entity.setPrice(new BigDecimal("100.00"));
		entity.setStock(3);
		entity.setActive(true);
		variant = variantRepository.save(entity);
	}

	/** Revenda: custo de compra 40 a R$ 100 no site → lucro 45,80 (45,80%). */
	@Test
	@DisplayName("Cadastrar custo de revenda devolve lucro e margem no preço atual")
	void saveResaleCost_ShouldReturnProfitAtCurrentPrice() throws Exception {
		mockMvc.perform(put(BASE_URL + "/" + variant.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"costType\":\"RESALE\",\"purchaseCost\":40.00}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.unitCost", is(40.0)))
				.andExpect(jsonPath("$.price", is(100.0)))
				.andExpect(jsonPath("$.unitProfit", is(45.8)))
				.andExpect(jsonPath("$.realizedMargin", is(0.458)));

		assertEquals(0, new BigDecimal("100.00")
				.compareTo(variantRepository.findById(variant.getId()).orElseThrow().getPrice()));
	}

	/** Cada alteração vira um novo registro e o vigente é o último. */
	@Test
	@DisplayName("Alterar o custo guarda histórico e a lista mostra o vigente")
	void changingCost_ShouldKeepHistory() throws Exception {
		saveResale("30.00");
		saveResale("35.00");

		mockMvc.perform(get(BASE_URL + "/" + variant.getId() + "/history"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()", is(2)));
		mockMvc.perform(get(BASE_URL).param("variantIds", variant.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].unitCost", is(35.0)));
	}

	/** Produto sem custo aparece no filtro e sai dele depois do cadastro. */
	@Test
	@DisplayName("Filtro de produtos sem custo")
	void missing_ShouldListVariantsWithoutCost() throws Exception {
		mockMvc.perform(get(BASE_URL + "/missing")).andExpect(status().isOk())
				.andExpect(jsonPath("$[*].variantId", hasItem(variant.getId().toString())));

		saveResale("30.00");

		mockMvc.perform(get(BASE_URL + "/missing")).andExpect(status().isOk())
				.andExpect(jsonPath("$[*].variantId", not(hasItem(variant.getId().toString()))));
	}

	/**
	 * Pedido pago do site com o produto: lucro real usa o custo cadastrado
	 * (100 − 40 − (100 × 13% + 1,20) = 45,80), sem margem fixa.
	 */
	@Test
	@DisplayName("Resumo calcula o lucro do site pelo custo do produto")
	void summary_ShouldUseProductCostForSiteProfit() throws Exception {
		saveResale("40.00");
		OrderEntity order = new OrderEntity();
		order.setId(UUID.randomUUID());
		order.setCustomerName("Cliente Teste");
		order.setCustomerEmail("cliente@teste.com");
		order.setStatus(OrderStatus.PAID);
		order.setTotalAmount(new BigDecimal("100.00"));
		order.setDiscount(BigDecimal.ZERO);
		order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8));
		order.setCreatedAt(OffsetDateTime.now(ZoneId.of("America/Sao_Paulo")).plusMinutes(1));
		OrderItemEntity item = new OrderItemEntity();
		item.setId(UUID.randomUUID());
		item.setOrder(order);
		item.setVariant(variant);
		item.setProduct(variant.getProduct());
		item.setProductName("Guia de revenda");
		item.setQuantity(1);
		item.setUnitPrice(new BigDecimal("100.00"));
		item.setTotalPrice(new BigDecimal("100.00"));
		order.getItems().add(item);
		orderRepository.save(order);

		mockMvc.perform(get("/api/admin/finance/summary").param("period", "7d"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.periodTotals.grossValueSite", is(100.0)))
				.andExpect(jsonPath("$.periodTotals.profitSite", is(45.8)))
				.andExpect(jsonPath("$.periodTotals.salesWithoutCost", is(0)));
	}

	/** Revenda sem custo de compra é recusada. */
	@Test
	@DisplayName("Revenda sem custo de compra é recusada")
	void saveResaleWithoutPurchaseCost_ShouldBeUnprocessable() throws Exception {
		mockMvc.perform(put(BASE_URL + "/" + variant.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"costType\":\"RESALE\"}"))
				.andExpect(status().isUnprocessableEntity());
	}

	/** Variante inexistente devolve 404. */
	@Test
	@DisplayName("Variante inexistente devolve 404")
	void saveUnknownVariant_ShouldReturnNotFound() throws Exception {
		mockMvc.perform(put(BASE_URL + "/" + UUID.randomUUID()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"costType\":\"RESALE\",\"purchaseCost\":10}"))
				.andExpect(status().isNotFound());
	}

	/** Só ADMIN acessa. */
	@Test
	@WithMockUser(username = "cliente", roles = {"CUSTOMER"})
	@DisplayName("Usuário sem papel ADMIN recebe 403")
	void withoutAdminRole_ShouldBeForbidden() throws Exception {
		mockMvc.perform(get(BASE_URL + "/missing")).andExpect(status().isForbidden());
		mockMvc.perform(put(BASE_URL + "/" + variant.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"costType\":\"RESALE\",\"purchaseCost\":10}"))
				.andExpect(status().isForbidden());
	}

	/**
	 * Cadastra custo de revenda via API.
	 *
	 * @param purchaseCost custo de compra
	 * @throws Exception quando a chamada falha
	 */
	private void saveResale(String purchaseCost) throws Exception {
		mockMvc.perform(put(BASE_URL + "/" + variant.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"costType\":\"RESALE\",\"purchaseCost\":" + purchaseCost + "}"))
				.andExpect(status().isOk());
	}
}
