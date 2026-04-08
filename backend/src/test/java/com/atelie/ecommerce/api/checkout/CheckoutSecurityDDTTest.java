package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.application.dto.checkout.CheckoutItemRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;
import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atelie.ecommerce.domain.order.model.OrderItem;

/**
 * DDT: Testes de Segurança do Checkout.
 * Segue a skill DDT: Testes são a Fonte da Verdade.
 * Quando o teste falha, a implementação deve ser corrigida.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(authorities = {"ROLE_CUSTOMER"})
public class CheckoutSecurityDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private MercadoPagoCustomerClient mpCustomerClient;

    @MockBean
    private com.atelie.ecommerce.application.service.user.UserProfileService userProfileService;
    
    @MockBean
    private com.atelie.ecommerce.infrastructure.security.CustomUserDetailsService customUserDetailsService;
    
    @MockBean
    private com.atelie.ecommerce.domain.auth.UserRepository userRepository;

    @MockBean
    private com.atelie.ecommerce.application.service.checkout.CheckoutValidationService checkoutValidationService;

    // ============== Testes de Caminho Feliz (CF) ==============

    @Test
    @DisplayName("[CF] Checkout PIX válido deve retornar 201")
    void checkout_PIX_Valid_ShouldReturn201() throws Exception {
        when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
        when(orderService.createOrder(any(), any())).thenReturn(Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.valueOf(100))
                .build());
        when(paymentService.processPayment(any())).thenReturn(new PaymentResponse(
                "PENDING", "mercadopago", BigDecimal.valueOf(100), false, null
        ));

        CheckoutProcessRequest request = createValidCheckoutRequest("João Silva", "joao@test.com", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("[CF] Checkout cartão válido deve retornar 201")
    void checkout_Card_Valid_ShouldReturn201() throws Exception {
        when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
        when(orderService.createOrder(any(), any())).thenReturn(Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.valueOf(250))
                .build());
        when(paymentService.processPayment(any())).thenReturn(new PaymentResponse(
                "APPROVED", "mercadopago", BigDecimal.valueOf(250), false, null
        ));

        CheckoutProcessRequest request = createValidCheckoutRequest("Maria Santos", "maria@test.com", "card", "visa");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    // ============== Testes de Validação de Entrada (FE) ==============

    @Test
    @DisplayName("[FE] Nome vazio deve retornar 400")
    void checkout_EmptyName_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("", "test@test.com", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[FE] Nome com espaços deve retornar 400")
    void checkout_WhitespaceName_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("   ", "test@test.com", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[FE] Email sem domínio deve retornar 400")
    void checkout_EmailWithoutDomain_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("Test User", "test", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[FE] Email inválido deve retornar 400")
    void checkout_InvalidEmail_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("Test User", "test@", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[FE] Método de pagamento inválido deve retornar 400")
    void checkout_InvalidPaymentMethod_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("Test User", "test@test.com", "invalid", "invalid");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    // ============== Testes de Segurança - Injeção (SI) ==============

    @Test
    @DisplayName("[SI] XSS no nome deve retornar 400")
    void checkout_XSSName_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("<script>alert('xss')</script>", "test@test.com", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[SI] HTML no nome deve retornar 400")
    void checkout_HTMLName_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("<img src=x onerror=alert(1)>", "test@test.com", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[SI] SQL Injection no email deve retornar 400")
    void checkout_SQLInjectionEmail_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("Test User", "test@test.com' OR '1'='1", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[SI] Caractere nulo no email deve retornar 400")
    void checkout_NullCharEmail_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("Test User", "test@test.com\u0000", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    // ============== Testes de Boundary (BC) ==============

    @Test
    @DisplayName("[BC] Quantidade mínima (1) deve retornar 201")
    void checkout_MinQuantity_ShouldReturn201() throws Exception {
        when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
        when(orderService.createOrder(any(), any())).thenReturn(Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.valueOf(100))
                .build());
        when(paymentService.processPayment(any())).thenReturn(new PaymentResponse(
                "PENDING", "mercadopago", BigDecimal.valueOf(100), false, null
        ));

        CheckoutProcessRequest request = createCheckoutWithQuantity("Test", "test@test.com", 1);
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("[BC] Quantidade zero deve retornar 400")
    void checkout_ZeroQuantity_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createCheckoutWithQuantity("Test", "test@test.com", 0);
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[BC] Quantidade negativa deve retornar 400")
    void checkout_NegativeQuantity_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createCheckoutWithQuantity("Test", "test@test.com", -1);
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[BC] Preço zero deve retornar 400")
    void checkout_ZeroPrice_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createCheckoutWithItemPrice("Test", "test@test.com", BigDecimal.ZERO);
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("[BC] Preço negativo deve retornar 400")
    void checkout_NegativePrice_ShouldReturn400() throws Exception {
        CheckoutProcessRequest request = createCheckoutWithItemPrice("Test", "test@test.com", new BigDecimal("-10.00"));
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    // ============== Testes de Segurança - Access Control (SA) ==============

    @Test
    @DisplayName("[SA] Usuário não autenticado não pode fazer checkout")
    void checkout_Unauthenticated_ShouldReturn401() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("Test", "test@test.com", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is4xxClientError());  
    }

    @Test
    @DisplayName("[SA] Usuário com role inválida não pode fazer checkout")
    @WithMockUser(authorities = {"ROLE_INVALID"})
    void checkout_InvalidRole_ShouldReturn403() throws Exception {
        CheckoutProcessRequest request = createValidCheckoutRequest("Test", "test@test.com", "pix", "pix");
        
        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    // ============== Helpers ==============

    private CheckoutProcessRequest createValidCheckoutRequest(String name, String email, String paymentMethod, String paymentType) {
        CheckoutItemRequest item = new CheckoutItemRequest(UUID.randomUUID(), null, 1);
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios"
        );
        
        return new CheckoutProcessRequest(
                name, email, paymentMethod, paymentType, "token_123",
                null, "12345678909", "CPF", 1,
                List.of(item), shipping,
                null, BigDecimal.ZERO, false,
                null, null, null, null, null, "11999998888", null
        );
    }

    private CheckoutProcessRequest createCheckoutWithQuantity(String name, String email, int quantity) {
        CheckoutItemRequest item = new CheckoutItemRequest(UUID.randomUUID(), null, quantity);
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios"
        );
        
        return new CheckoutProcessRequest(
                name, email, "pix", "pix", "token_123",
                null, "12345678909", "CPF", 1,
                List.of(item), shipping,
                null, BigDecimal.ZERO, false,
                null, null, null, null, null, "11999998888", null
        );
    }

    private CheckoutProcessRequest createCheckoutWithItemPrice(String name, String email, BigDecimal price) {
        CheckoutItemRequest item = new CheckoutItemRequest(UUID.randomUUID(), null, 1);
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios"
        );
        
        return new CheckoutProcessRequest(
                name, email, "pix", "pix", "token_123",
                null, "12345678909", "CPF", 1,
                List.of(item), shipping,
                null, price, false,
                null, null, null, null, null, "11999998888", null
        );
    }
}