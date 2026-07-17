package com.atelie.ecommerce.infrastructure.shipping.melhorenvio.adapter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;

@ExtendWith(MockitoExtension.class)
class MelhorEnvioGatewayAdapterValidationTest {

    @Mock
    private MelhorEnvioClient client;
    @Mock
    private MelhorEnvioAuthService authService;
    @Mock
    private JpaProductRepository productRepository;

    private MelhorEnvioGatewayAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new MelhorEnvioGatewayAdapter(client, authService, productRepository);
    }

    @ParameterizedTest(name = "{0} - {1}")
    @MethodSource("provideServiceIdScenarios")
    @DisplayName("DDT: prepareCartPayload serviceId validation")
    void serviceIdValidation_DDT(
            String id, String description, String serviceId,
            boolean expectSuccess, String expectedErrorMessage
    ) {
        Order order = createOrder(serviceId);
        Map<String, Object> seller = Map.of(
                "name", "Atelie",
                "email", "test@test.com",
                "cep", "01310100",
                "phone", "11999999999",
                "document", "12345678909",
                "address", "Rua A",
                "number", "123",
                "district", "Centro"
        );

        if (expectSuccess) {
            ProductEntity product = ProductEntity.builder()
                    .id(UUID.randomUUID())
                    .active(true)
                    .build();
            product.setWeight(new BigDecimal("0.5"));
            product.setHeight(new BigDecimal("10"));
            product.getMainVariant().setWidth(new BigDecimal("15"));
            product.getMainVariant().setLength(new BigDecimal("20"));

            when(productRepository.findById(any(UUID.class)))
                    .thenReturn(Optional.of(product));
            when(authService.getValidToken(anyString())).thenReturn("valid-token");
            when(authService.getBaseUrl(anyString())).thenReturn("https://sandbox.melhorenvio.com");
            when(client.addToCart(anyString(), anyString(), anyMap()))
                    .thenReturn(Map.of("id", "external-123"));

            Optional<String> result = adapter.addToCart(order, seller);

            assertTrue(result.isPresent(), "Should succeed for valid serviceId: " + serviceId);
            verify(client).addToCart(anyString(), anyString(), argThat(payload -> {
                Object service = payload.get("service");
                return service instanceof Integer && service.equals(Integer.parseInt(serviceId));
            }));
        } else {
            when(authService.getValidToken(anyString())).thenReturn("valid-token");
            when(authService.getBaseUrl(anyString())).thenReturn("https://sandbox.melhorenvio.com");

            Optional<String> result = adapter.addToCart(order, seller);

            assertFalse(result.isPresent(), "Should fail for invalid serviceId: " + serviceId);
            verify(client, never()).addToCart(anyString(), anyString(), anyMap());
        }
    }

    private static Stream<Arguments> provideServiceIdScenarios() {
        return Stream.of(
                Arguments.of("VL01", "Valid numeric serviceId", "1", true, null),
                Arguments.of("VL02", "Another valid numeric serviceId", "12345", true, null),
                Arguments.of("VL03", "Null serviceId", null, false, "shippingServiceId inválido"),
                Arguments.of("VL04", "Non-numeric serviceId (name)", "PAC", false, "shippingServiceId inválido"),
                Arguments.of("VL05", "Alphanumeric serviceId", "ABC123", false, "shippingServiceId inválido"),
                Arguments.of("VL06", "Empty string serviceId", "", false, "shippingServiceId inválido"),
                Arguments.of("VL07", "Special chars serviceId", "1@3", false, "shippingServiceId inválido")
        );
    }

    private Order createOrder(String shippingServiceId) {
        Order order = Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PAID)
                .customerName("Client")
                .customerEmail("client@test.com")
                .shippingServiceId(shippingServiceId)
                .shippingServiceName("PAC")
                .shippingCost(new BigDecimal("15.00"))
                .totalAmount(new BigDecimal("100.00"))
                .build();

        var item = OrderItem.builder()
                .id(UUID.randomUUID().toString())
                .productId(UUID.randomUUID().toString())
                .productName("Product")
                .quantity(1)
                .price(new BigDecimal("100.00"))
                .build();

        order.setItems(List.of(item));
        return order;
    }
}
