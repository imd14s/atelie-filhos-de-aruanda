package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.application.dto.checkout.CheckoutItemRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(authorities = {"ROLE_CUSTOMER"})
public class CheckoutDDTTest {

    @Autowired
    private org.springframework.web.context.WebApplicationContext context;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        // Garantindo que o UserPrincipal esteja disponível para o @AuthenticationPrincipal
        UUID userId = UUID.randomUUID();
        com.atelie.ecommerce.application.security.UserPrincipal principal = 
            com.atelie.ecommerce.application.security.UserPrincipal.create(
                userId.toString(), "Test", "test@test.com", null, 
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
        
        org.springframework.security.core.Authentication auth = 
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private MercadoPagoCustomerClient mpCustomerClient;

    @MockBean
    private com.atelie.ecommerce.domain.catalog.gateway.ProductGateway productGateway;

    @MockBean
    private com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway variantGateway;

    @MockBean
    private com.atelie.ecommerce.application.service.inventory.InventoryService inventoryService;

    @MockBean
    private com.atelie.ecommerce.application.service.marketing.CouponService couponService;

    @MockBean
    private com.atelie.ecommerce.application.service.user.UserProfileService userProfileService;

    static java.util.stream.Stream<org.junit.jupiter.params.provider.Arguments> provideCheckoutScenarios() {
        return java.util.stream.Stream.of(
            org.junit.jupiter.params.provider.Arguments.of(
                "Joao Pix", "joao.pix@test.com", "pix", "67563895809", "(11) 99999-8888",
                HttpStatus.CREATED, "pending"
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                "Maria Card", "maria.card@test.com", "card", "67563895809", "(11) 99999-8888",
                HttpStatus.CREATED, "approved"
            )
        );
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.MethodSource("provideCheckoutScenarios")
    @DisplayName("DDT: Deve processar diferentes cenários de checkout")
    void processCheckout_DDT(String name, String email, String method, String document, String phone, 
                            HttpStatus expectedHttpStatus, String expectedPaymentStatus) throws Exception {
        UUID productId = UUID.randomUUID();
        List<CheckoutItemRequest> items = List.of(new CheckoutItemRequest(productId, null, 1));
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios"
        );
        CheckoutProcessRequest request = new CheckoutProcessRequest(
                name, email, method, method.equals("pix") ? "pix" : "visa", 
                "token_123", "card_123", 
                document, "CPF", 1, items, shipping, 
                null, BigDecimal.ZERO, false, "issuer_123", 
                "google", "cpc", "campaign", "device_123", phone, "123"
        );

        Order mockOrder = Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("100.00"))
                .items(List.of())
                .shippingCost(BigDecimal.ZERO)
                .discount(BigDecimal.ZERO)
                .build();

        com.atelie.ecommerce.domain.payment.model.PaymentResponse mockPayment = 
            new com.atelie.ecommerce.domain.payment.model.PaymentResponse(
                expectedPaymentStatus, "MERCADOPAGO", new BigDecimal("100.00"), false, 
                new com.atelie.ecommerce.domain.payment.model.PaymentMetadata(
                    method.equals("pix") ? "qr_pix" : null, null, expectedPaymentStatus, null, null, null)
            );

        when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
        
        com.atelie.ecommerce.domain.catalog.model.Product mockProduct = 
            com.atelie.ecommerce.domain.catalog.model.Product.builder()
                .id(productId)
                .name("Test Product")
                .active(true)
                .price(new BigDecimal("100.00"))
                .build();
        when(productGateway.findById(any(UUID.class))).thenReturn(java.util.Optional.of(mockProduct));
        
        com.atelie.ecommerce.domain.catalog.model.ProductVariant mockVariant = 
            com.atelie.ecommerce.domain.catalog.model.ProductVariant.builder()
                .id(productId)
                .name("Test Variant")
                .active(true)
                .price(new BigDecimal("100.00"))
                .stockQuantity(100)
                .build();
        when(variantGateway.findById(any(UUID.class))).thenReturn(java.util.Optional.of(mockVariant));
        
        when(inventoryService.getStock(any(UUID.class))).thenReturn(100);
        
        // Mock UserProfileService required by CheckoutService
        doNothing().when(userProfileService).updateProfileIfMissing(any(), any(), any(), any());
        
        when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
        when(paymentService.processPayment(any())).thenReturn(mockPayment);

        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(expectedHttpStatus.value()))
                .andExpect(jsonPath("$.payment.status").value(expectedPaymentStatus));
    }

    @Test
    @DisplayName("Deve retornar 409 se houver pedido duplicado (violação de integridade)")
    void checkout_DuplicateOrderUniqueConstraint_ReturnsConflict() throws Exception {
        UUID productId = UUID.randomUUID();
        CheckoutItemRequest item = new CheckoutItemRequest(productId, null, 1);
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios"
        );
        CheckoutProcessRequest request = new CheckoutProcessRequest(
                "João", "joao@test.com", "pix", "pix", null, null, 
                "19128543087", "CPF", 1, List.of(item), shipping, 
                null, BigDecimal.ZERO, false, null, null, null, null, null, "(11) 99999-8888", null
        );

        when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
        when(orderService.createOrder(any(), any()))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("duplicate key value violates unique constraint"));

        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is4xxClientError());
    }
}
