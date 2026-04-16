package com.atelie.ecommerce.integration;

import com.atelie.ecommerce.application.dto.checkout.CheckoutItemRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.inventory.jpa.JpaInventoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(authorities = {"ROLE_ADMIN"})
public class StockMovementDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JpaProductRepository productRepository;

    @Autowired
    private JpaProductVariantRepository variantRepository;

    @Autowired
    private JpaUserRepository userRepository;

    @Autowired
    private JpaOrderRepository jpaOrderRepository;

    @Autowired
    private JpaInventoryRepository jpaInventoryRepository;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ObjectMapper objectMapper;

@Autowired
	private EntityManager entityManager;

	@Autowired
	private JpaServiceProviderRepository serviceProviderRepository;

	@MockBean
	private PaymentGatewayPort paymentGatewayPort;

	private UUID productUuid;
    private UUID variantUuid;
    private UserPrincipal adminPrincipal;

@BeforeEach
	void setUp() {
		// Deletar na ordem correta devido a chaves estrangeiras (Reverse Dependency Order)
		jpaOrderRepository.deleteAll();
		jpaInventoryRepository.deleteAll();
		variantRepository.deleteAll();
		productRepository.deleteAll();
		userRepository.deleteAll();
		serviceProviderRepository.deleteAll();

		// 0. Criar provedor de serviço de pagamento para testes
		ServiceProviderEntity paymentProvider = ServiceProviderEntity.builder()
			.id(UUID.randomUUID())
			.serviceType(ServiceType.PAYMENT)
			.code("MERCADO_PAGO")
			.name("Mercado Pago")
			.enabled(true)
			.priority(1)
			.driverKey("mercadopago")
			.healthEnabled(true)
			.createdAt(java.time.LocalDateTime.now())
			.updatedAt(java.time.LocalDateTime.now())
			.build();
		serviceProviderRepository.save(paymentProvider);

		// 1. Criar e persistir um Usuário Real (necessário para o CheckoutService/UserProfileService)
        UUID userId = UUID.randomUUID();
        UserEntity testUser = UserEntity.builder()
                .id(userId)
                .name("Admin Teste")
                .email("admin@atelie.com")
                .password("encoded_pass")
                .role("ADMIN")
                .active(true)
                .emailVerified(true)
                .createdAt(java.time.LocalDateTime.now())
                .build();
        userRepository.save(testUser);

        // 2. Criar Principal sincronizado com o ID do banco
        adminPrincipal = UserPrincipal.create(
                userId.toString(),
                "Admin Teste",
                "admin@atelie.com",
                "pass",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
                false
        );

        ProductEntity product = ProductEntity.builder()
                .id(UUID.randomUUID())
                .name("Produto Teste Estoque")
                .price(new BigDecimal("100.00"))
                .active(true)
                .build();
        product = productRepository.save(product);
        productUuid = product.getId();

        ProductVariantEntity variant = ProductVariantEntity.builder()
                .id(UUID.randomUUID())
                .product(product)
                .sku("SKU-ESTOQUE-001")
                .price(new BigDecimal("100.00"))
                .stockQuantity(10)
                .active(true)
                .build();
        variant = variantRepository.save(variant);
        variantUuid = variant.getId();

// Registrar saldo inicial via InventoryService para auditoria
		inventoryService.addMovement(
			variantUuid,
			MovementType.IN,
			10,
			"Saldo Inicial Teste",
			"Setup"
		);

		// Configurar mock do gateway de pagamento
		TransactionResult mockResult = TransactionResult.builder()
			.status("PENDING")
			.statusDetail("pending_waiting_payment")
			.amount(new BigDecimal("100.00"))
			.sandbox(true)
			.error(false)
			.qrCode("test_qr_code")
			.qrCodeBase64("test_qr_code_base64")
			.build();
		when(paymentGatewayPort.processPayment(any())).thenReturn(mockResult);

		entityManager.flush();
		entityManager.clear();
	}

    record StockScenario(
            String id,
            String description,
            int purchaseQuantity,
            boolean cancelAfter,
            int expectedFinalStock,
            int expectedHttpStatus
    ) {}

    static Stream<StockScenario> stockScenarios() {
        return Stream.of(
                new StockScenario("ST01", "Compra simples reduz estoque corretamente", 1, false, 9, 201),
                new StockScenario("ST02", "Cancelamento restaura estoque corretamente", 2, true, 10, 201),
                new StockScenario("ST03", "Compra de todo o estoque (limite)", 10, false, 0, 201),
                new StockScenario("ST04", "Tentativa de compra acima do estoque (erro)", 11, false, 10, 422)
        );
    }

    private CheckoutProcessRequest createValidRequest(UUID productId, UUID variantUuid, int quantity) {
        var shipping = new CheckoutShippingRequest(
                "Rua Teste",
                "123",
                "Complemento",
                "Bairro",
                "Cidade",
                "SP",
                "01234-567",
                BigDecimal.TEN,
                "PAC"
        );

        return new CheckoutProcessRequest(
                "Test Customer",
                "test@example.com",
                "pix",
                null,
                null,
                null,
                "45322178228", // Golden CPF (Válido)
                "cpf",
                1,
                List.of(new CheckoutItemRequest(productId, variantUuid, quantity)),
                shipping,
                null,
                BigDecimal.ZERO,
                false,
                null,
                null,
                null,
                null,
                null,
                "+5511999999999",
                null
        );
    }

    @ParameterizedTest
    @MethodSource("stockScenarios")
    @DisplayName("DDT: Validação de Movimentação de Estoque")
    void shouldValidateStockMovement(StockScenario scenario) throws Exception {
        // 1. Preparar Checkout
        CheckoutProcessRequest request = createValidRequest(productUuid, variantUuid, scenario.purchaseQuantity());

        // 2. Executar Compra (Autenticada com UserPrincipal)
        var result = mockMvc.perform(post("/api/checkout")
                .with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andDo(print());

        // 3. Validar Status HTTP
        if (scenario.expectedHttpStatus() == 201) {
            result.andExpect(status().isCreated());
            
            entityManager.flush();
            entityManager.clear();

            // 4. Verificar Redução via InventoryService (Fonte da Verdade)
            int currentStock = inventoryService.getStock(variantUuid);
            
            if (scenario.cancelAfter()) {
                // Simular Cancelamento
                String content = result.andReturn().getResponse().getContentAsString();
                String orderId = objectMapper.readTree(content).get("orderId").asText();
                
                orderService.cancelOrder(UUID.fromString(orderId), "Teste de cancelamento", adminPrincipal);
                
                entityManager.flush();
                entityManager.clear();

                // Validar Restauração
                assertThat(inventoryService.getStock(variantUuid)).isEqualTo(scenario.expectedFinalStock());
            } else {
                assertThat(currentStock).isEqualTo(scenario.expectedFinalStock());
            }
        } else {
            // Cenário de erro (Estoque insuficiente)
            result.andExpect(status().is(scenario.expectedHttpStatus()));
            assertThat(inventoryService.getStock(variantUuid)).isEqualTo(scenario.expectedFinalStock());
        }
    }

    @Test
    @DisplayName("ST06: Atualização Manual de Estoque")
    void shouldHandleManualStockUpdate() throws Exception {
        // 1. Verificar estoque inicial (10 conforme setUp)
        assertThat(inventoryService.getStock(variantUuid)).isEqualTo(10);

        // 2. Simular atualização via Patch (mudar para 15)
        String patchPayload = """
            {
                "variants": [
                    {
                        "id": "%s",
                        "stockQuantity": 15
                    }
                ]
            }
            """.formatted(variantUuid);

        mockMvc.perform(patch("/api/products/" + productUuid)
                .with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON)
                .content(patchPayload))
                .andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        // 3. Validar se refletiu na auditoria de estoque
        assertThat(inventoryService.getStock(variantUuid)).isEqualTo(15);
    }

    @Test
    @DisplayName("ST05: Múltiplas compras sucessivas")
    void shouldHandleMultiplePurchases() throws Exception {
        int initialStock = 10;
        int purchases = 5;
        int quantityPerPurchase = 1;

        for (int i = 1; i <= purchases; i++) {
            CheckoutProcessRequest request = createValidRequest(productUuid, variantUuid, quantityPerPurchase);

            mockMvc.perform(post("/api/checkout")
                    .with(user(adminPrincipal))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andDo(print())
                    .andExpect(status().isCreated());
        }

        entityManager.flush();
        entityManager.clear();

        // Saldo final deve ser 10 - 5 = 5
        assertThat(inventoryService.getStock(variantUuid)).isEqualTo(5);
    }

}
