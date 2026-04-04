package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.api.checkout.dto.CheckoutItemRequest;
import com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.api.checkout.dto.CheckoutShippingRequest;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DDT: Testes Orientados a Dados com Matriz de Segurança.
 * Segue a skill DDT: Partição de Equivalência, Boundary Value e Análise de Vetores de Ataque.
 * 
 * Matriz inclui:
 * - expectedErrorType: tipo de erro esperado (VALIDATION, SECURITY, BUSINESS)
 * - securityLevel: nível de criticidade de segurança (LOW, MEDIUM, HIGH, CRITICAL)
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

    private record SecurityScenario(
            String description,
            String customerName,
            String email,
            String paymentMethod,
            String paymentType,
            HttpStatus expectedStatus,
            String expectedErrorType,
            String securityLevel
    ) {}

    private static Stream<Arguments> provideSecurityScenarios() {
        return Stream.of(
            Arguments.of(new SecurityScenario(
                    "Caminho Feliz: PIX válido",
                    "João Silva", "joao@test.com", "pix", "pix",
                    HttpStatus.CREATED, "NONE", "LOW"
            )),
            Arguments.of(new SecurityScenario(
                    "Caminho Feliz: Cartão válido",
                    "Maria Santos", "maria@test.com", "card", "visa",
                    HttpStatus.CREATED, "NONE", "LOW"
            )),
            Arguments.of(new SecurityScenario(
                    "Bordas: Nome com espaço em branco",
                    "   ", "test@test.com", "pix", "pix",
                    HttpStatus.BAD_REQUEST, "VALIDATION", "MEDIUM"
            )),
            Arguments.of(new SecurityScenario(
                    "Bordas: Email sem domínio",
                    "Test User", "test", "pix", "pix",
                    HttpStatus.BAD_REQUEST, "VALIDATION", "MEDIUM"
            )),
            Arguments.of(new SecurityScenario(
                    "Bordas: Email com domínio inválido",
                    "Test User", "test@", "pix", "pix",
                    HttpStatus.BAD_REQUEST, "VALIDATION", "MEDIUM"
            )),
            Arguments.of(new SecurityScenario(
                    "Bordas: Método de pagamento inválido",
                    "Test User", "test@test.com", "invalid", "invalid",
                    HttpStatus.BAD_REQUEST, "VALIDATION", "LOW"
            )),
            Arguments.of(new SecurityScenario(
                    "Segurança: XSS no nome (script injection)",
                    "<script>alert('xss')</script>", "test@test.com", "pix", "pix",
                    HttpStatus.BAD_REQUEST, "SECURITY", "HIGH"
            )),
            Arguments.of(new SecurityScenario(
                    "Segurança: HTML no nome",
                    "<img src=x onerror=alert(1)>", "test@test.com", "pix", "pix",
                    HttpStatus.BAD_REQUEST, "SECURITY", "HIGH"
            )),
            Arguments.of(new SecurityScenario(
                    "Segurança: SQL Injection no email",
                    "Test User", "test@test.com' OR '1'='1", "pix", "pix",
                    HttpStatus.BAD_REQUEST, "SECURITY", "CRITICAL"
            )),
            Arguments.of(new SecurityScenario(
                    "Segurança: Email com caractere nulo",
                    "Test User", "test@test.com\u0000", "pix", "pix",
                    HttpStatus.BAD_REQUEST, "SECURITY", "HIGH"
            ))
        );
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("provideSecurityScenarios")
    @DisplayName("Teste de Segurança DDT: Validar cenários de validação e ataque")
    void checkout_SecurityDDT(SecurityScenario scenario) throws Exception {
        UUID productId = UUID.randomUUID();
        CheckoutItemRequest item = new CheckoutItemRequest(productId, null, 1);
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios"
        );
        
        CheckoutProcessRequest request = new CheckoutProcessRequest(
                scenario.customerName(),
                scenario.email(),
                scenario.paymentMethod(),
                scenario.paymentType(),
                "token_123",
                null,
                "12345678909",
                "CPF",
                1,
                List.of(item),
                shipping,
                null,
                BigDecimal.ZERO,
                false,
                null, null, null, null, null, null, null
        );

        when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
        when(orderService.createOrder(any(), any())).thenReturn(null);
        when(paymentService.processPayment(any())).thenReturn(null);

        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(scenario.expectedStatus().value()));
    }

    private record BoundaryScenario(
            String description,
            Integer quantity,
            BigDecimal itemPrice,
            HttpStatus expectedStatus,
            String boundaryType
    ) {}

    private static Stream<Arguments> provideBoundaryScenarios() {
        return Stream.of(
            Arguments.of(new BoundaryScenario(
                    "Bordas: Quantidade mínima (1)",
                    1, new BigDecimal("100.00"),
                    HttpStatus.CREATED, "MIN"
            )),
            Arguments.of(new BoundaryScenario(
                    "Bordas: Quantidade zero (inválido)",
                    0, new BigDecimal("100.00"),
                    HttpStatus.BAD_REQUEST, "INVALID"
            )),
            Arguments.of(new BoundaryScenario(
                    "Bordas: Quantidade negativa (inválido)",
                    -1, new BigDecimal("100.00"),
                    HttpStatus.BAD_REQUEST, "INVALID"
            )),
            Arguments.of(new BoundaryScenario(
                    "Bordas: Quantidade muito alta (1000)",
                    1000, new BigDecimal("100.00"),
                    HttpStatus.CREATED, "HIGH"
            )),
            Arguments.of(new BoundaryScenario(
                    "Bordas: Preço zero",
                    1, BigDecimal.ZERO,
                    HttpStatus.BAD_REQUEST, "MIN"
            )),
            Arguments.of(new BoundaryScenario(
                    "Bordas: Preço negativo",
                    1, new BigDecimal("-10.00"),
                    HttpStatus.BAD_REQUEST, "INVALID"
            )),
            Arguments.of(new BoundaryScenario(
                    "Bordas: Preço com muitas casas decimais",
                    1, new BigDecimal("100.999"),
                    HttpStatus.CREATED, "DECIMAL"
            ))
        );
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("provideBoundaryScenarios")
    @DisplayName("Teste de Boundary Value: Validar extremos de valores numéricos")
    void checkout_BoundaryDDT(BoundaryScenario scenario) throws Exception {
        CheckoutItemRequest item = new CheckoutItemRequest(UUID.randomUUID(), null, scenario.quantity());
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios"
        );
        
        CheckoutProcessRequest request = new CheckoutProcessRequest(
                "Test User", "test@test.com", "pix", "pix", "token_123",
                null, "12345678909", "CPF", 1,
                List.of(item), shipping,
                null, BigDecimal.ZERO, false,
                null, null, null, null, null, null, null
        );

        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(scenario.expectedStatus().value()));
    }
}