package com.atelie.ecommerce.application.service.checkout;

import com.atelie.ecommerce.domain.payment.model.PaymentMetadata;
import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutResult;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * DDT: CheckoutServiceDDTTest - Matriz de Orquestração de Pagamentos e Pedidos.
 * Valida a integração entre OrderService, PaymentService e UserProfileService.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: CheckoutService - Matriz de Orquestração")
class CheckoutServiceDDTTest {

    @Mock
    private OrderService orderService;
    @Mock
    private PaymentService paymentService;
    @Mock
    private UserProfileService userProfileService;
    @Mock
    private CheckoutValidationService validationService;

    @InjectMocks
    private CheckoutService checkoutService;

    @DisplayName("DDT: Processamento de Checkout - Matriz de Fluxos")
    @ParameterizedTest(name = "{0}: Auth={1}, Status={2}")
    @MethodSource("provideCheckoutScenarios")
    void processCheckout_DDT(String scenario, boolean authenticated, String status, String paymentMethod, Class<? extends Exception> expectedException) {
        // Arrange
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = authenticated 
            ? UserPrincipal.create(userId.toString(), "Test", "test@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false)
            : null;
        
        CheckoutProcessRequest request = createRequest(paymentMethod);
        
        if (expectedException == null) {
            Order mockOrder = Order.builder()
                    .id(UUID.randomUUID().toString())
                    .status(OrderStatus.PENDING)
                    .totalAmount(BigDecimal.valueOf(100))
                    .shippingCost(BigDecimal.TEN)
                    .discount(BigDecimal.ZERO)
                    .items(List.of())
                    .build();
            
            when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
            
            PaymentResponse paymentResponse = new PaymentResponse(
                    status, "MERCADO_PAGO", BigDecimal.valueOf(110), false,
                    new PaymentMetadata(null, null, null, "ext-123", null, null)
            );
            when(paymentService.processPayment(any())).thenReturn(paymentResponse);
            
            // Act
            CheckoutResult result = checkoutService.processCheckout(request, principal);
            
            // Assert
            assertNotNull(result);
            assertEquals(status, result.payment().status());
            verify(orderService).createOrder(any(), any());
            if (authenticated) {
                verify(userProfileService).updateProfileIfMissing(eq(userId), any(), any(), any());
            }
        } else {
            // Act & Assert
            assertThrows(expectedException, () -> checkoutService.processCheckout(request, principal));
        }
    }

    private static Stream<Arguments> provideCheckoutScenarios() {
        return Stream.of(
            Arguments.of("CF-SucessoPIX", true, "pending", "pix", null),
            Arguments.of("CF-SucessoCartao", true, "approved", "card", null),
            Arguments.of("CF-Anonimo", false, "pending", "pix", null),
            Arguments.of("FE-PagamentoRejeitado", true, "rejected", "card", null)
        );
    }

    private CheckoutProcessRequest createRequest(String method) {
        return new CheckoutProcessRequest(
            "João", "joao@test.com", method, "method_id", "token", null,
            "12345678901", "CPF", "11988887777", 1,
            List.of(new CheckoutProcessRequest.CheckoutItem(UUID.randomUUID(), null, 1)),
            new CheckoutProcessRequest.CheckoutShipping("Rua A", "123", null, "Centro", "Cidade", "SP", "12345678", BigDecimal.TEN, "correios"),
            null, BigDecimal.ZERO, false, null, null, null, null, null, null
        );
    }
}