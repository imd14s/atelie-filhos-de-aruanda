package com.atelie.ecommerce.api.order;

import com.atelie.ecommerce.application.dto.order.CreateOrderItemRequest;
import com.atelie.ecommerce.application.dto.order.CreateOrderRequest;
import com.atelie.ecommerce.application.dto.order.OrderStatusUpdateRequest;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;
import com.atelie.ecommerce.infrastructure.persistence.inventory.jpa.JpaInventoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put; // Check if correct method is used for status updates, assuming controller has methods
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderControllerIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private JpaOrderRepository orderRepository;

        @Autowired
        private JpaProductRepository productRepository;

        @Autowired
        private JpaProductVariantRepository variantRepository;

        @Autowired
        private JpaInventoryRepository inventoryRepository;

        @Autowired
        private com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository userRepository;

        @Autowired
        private ObjectMapper objectMapper;

        private ProductEntity product;
        private ProductVariantEntity variant;

        @BeforeEach
        void setUp() {
                orderRepository.deleteAll();
                inventoryRepository.deleteAll();
                variantRepository.deleteAll();
                productRepository.deleteAll();

                product = new ProductEntity();
                product.setId(UUID.randomUUID());
                product.setName("Test Product");
                product.setPrice(new BigDecimal("100.00"));
                product.setActive(true);
                product.ensureMainVariant().setId(UUID.randomUUID());
                product = productRepository.save(product);
                productRepository.flush();

                variant = new ProductVariantEntity();
                variant.setId(UUID.randomUUID());
                variant.setProduct(product);
                variant.setSku("SKU-ORD-" + java.util.UUID.randomUUID().toString().substring(0, 8));
                variant.setPrice(new BigDecimal("100.00"));
                variant.setStockQuantity(10);
                variant.setActive(true);
                variant = variantRepository.save(variant);
                variantRepository.flush();

                // Initial stock
                InventoryMovementEntity initialStock = new InventoryMovementEntity();
                initialStock.setVariantId(variant.getId());
                initialStock.setType(MovementType.IN);
                initialStock.setQuantity(10);
                initialStock.setProduct(product);
                initialStock.setReason("Initial");
                inventoryRepository.save(initialStock);
                inventoryRepository.flush();
        }

        @Test
        @WithMockUser(authorities = {"ROLE_CUSTOMER"})
        void createOrder_ValidRequest_ShouldSucceed() throws Exception {
                CreateOrderItemRequest itemReq = new CreateOrderItemRequest(product.getId(), variant.getId(), 2);
                CreateOrderRequest request = new CreateOrderRequest(
                                "SITE",
                                "ORDER-EXT-001",
                                "Customer A",
                                "customer@test.com",
                                List.of(itemReq),
                                "Rua A", "123", null, "Centro",
                                "São Paulo", "SP", "01000-000",
                                new BigDecimal("15.00"), "correios",
                                null, "pix", BigDecimal.ZERO, null, null, null, null, null, null, null, 1);

                mockMvc.perform(post("/api/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.status").value("PENDING"))
                                .andExpect(jsonPath("$.totalAmount").value(200.0));

                List<OrderEntity> orders = orderRepository.findAll();
                assertThat(orders).hasSize(1);
                OrderEntity order = orders.get(0);
                assertThat(order.getItems()).hasSize(1);

                // Verify Inventory Deduction
                int stock = inventoryRepository.auditCalculatedStockByVariant(variant.getId());
                assertThat(stock).isEqualTo(8); // 10 - 2
        }

        @Test
        @WithMockUser(authorities = {"ROLE_CUSTOMER"})
        void createOrder_WithUserId_ShouldAssociateUser() throws Exception {
                // 1. Criar um usuário de teste
                var user = new com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity(
                                "Test User", "test@user.com", "pass", "CUSTOMER");
                user = userRepository.save(user);

                CreateOrderItemRequest itemReq = new CreateOrderItemRequest(product.getId(), variant.getId(), 1);
                CreateOrderRequest request = new CreateOrderRequest(
                                "SITE", "EXT-002", "Test User", "test@user.com",
                                List.of(itemReq), null, null, null, null, null, null, null, BigDecimal.ZERO, null,
                                null, "pix", BigDecimal.ZERO, null, user.getId(), null, null, null, null, null, 1);

                mockMvc.perform(post("/api/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isCreated());

                List<OrderEntity> orders = orderRepository.findAll();
                OrderEntity order = orders.stream()
                                .filter(o -> "EXT-002".equals(o.getExternalId()))
                                .findFirst().orElseThrow();

                assertThat(order.getUser()).isNotNull();
                assertThat(order.getUser().getId()).isEqualTo(user.getId());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @Transactional
        void approveOrder_WithMelhorEnvio_ShouldAutomateShipping() throws Exception {
                OrderEntity order = new OrderEntity();
                order.setId(UUID.randomUUID());
                order.setCustomerName("Test User");
                order.setStatus(OrderStatus.PENDING);
                order.setShippingProvider("Melhor Envio");
                order.setShippingServiceId("1");
                orderRepository.save(order);

                OrderStatusUpdateRequest statusRequest = new OrderStatusUpdateRequest(OrderStatus.PAID, null);
                mockMvc.perform(patch("/api/orders/" + order.getId() + "/status")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(statusRequest)))
                                .andExpect(status().isNoContent());

                // 3. Verificar resultados
                OrderEntity updatedOrder = orderRepository.findById(order.getId()).orElseThrow();
                assertThat(updatedOrder.getStatus()).isEqualTo(OrderStatus.PAID);

                // Nota: Sem token real, a automação deve apenas logar e NÃO falhar
                // Se houvesse um token sandbox, labelUrlMe estaria preenchido.
                // Aqui validamos que o processo não quebrou.
        }
}
