package com.atelie.ecommerce.api.order.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;

import com.atelie.ecommerce.application.dto.order.OrderItemResponse;
import com.atelie.ecommerce.application.dto.order.OrderResponse;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;

class OrderMapperDDTTest {

    private final OrderMapper mapper = Mappers.getMapper(OrderMapper.class);

    @Nested
    @DisplayName("OrderMapper - toResponse Tests")
    class ToResponseTests {

        @Test
        void toResponse_NullOrder_ReturnsNull() {
            OrderResponse result = mapper.toResponse(null);
            assertNull(result);
        }

        @Test
        void toResponse_CompleteOrder_MapsAllFields() {
            String orderId = UUID.randomUUID().toString();
            LocalDateTime now = LocalDateTime.now();

            Order order = Order.builder()
                    .id(orderId)
                    .userId(UUID.randomUUID().toString())
                    .totalAmount(new BigDecimal("299.90"))
                    .status(OrderStatus.PAID)
                    .shippingStreet("Rua Teste")
                    .shippingNumber("123")
                    .shippingComplement("Apto 45")
                    .shippingNeighborhood("Centro")
                    .shippingCity("São Paulo")
                    .shippingState("SP")
                    .shippingZipCode("01000-000")
                    .build();

            OrderResponse result = mapper.toResponse(order);

            assertNotNull(result);
            assertNotNull(result.id());
            assertEquals("Rua Teste, 123 (Apto 45) - Centro, São Paulo - SP, 01000-000", result.shippingAddress());
        }

        @Test
        void toResponse_OrderWithoutComplement_FormatsAddressWithoutComplement() {
            Order order = Order.builder()
                    .id(UUID.randomUUID().toString())
                    .shippingStreet("Av. Principal")
                    .shippingNumber("500")
                    .shippingComplement(null)
                    .shippingNeighborhood("Jardim")
                    .shippingCity("Campinas")
                    .shippingState("SP")
                    .shippingZipCode("13000-000")
                    .build();

            OrderResponse result = mapper.toResponse(order);

            assertNotNull(result);
            assertEquals("Av. Principal, 500 - Jardim, Campinas - SP, 13000-000", result.shippingAddress());
        }

        @Test
        void toResponse_OrderWithEmptyComplement_FormatsAddressWithoutComplement() {
            Order order = Order.builder()
                    .id(UUID.randomUUID().toString())
                    .shippingStreet("Av. Secundária")
                    .shippingNumber("100")
                    .shippingComplement("")
                    .shippingNeighborhood("Parque")
                    .shippingCity("Rio de Janeiro")
                    .shippingState("RJ")
                    .shippingZipCode("20000-000")
                    .build();

            OrderResponse result = mapper.toResponse(order);

            assertNotNull(result);
            assertEquals("Av. Secundária, 100 - Parque, Rio de Janeiro - RJ, 20000-000", result.shippingAddress());
        }

        @Test
        void toResponse_NullShippingStreet_ReturnsNull() {
            Order order = Order.builder()
                    .id(UUID.randomUUID().toString())
                    .shippingStreet(null)
                    .build();

            OrderResponse result = mapper.toResponse(order);

            assertNotNull(result);
            assertNull(result.shippingAddress());
        }

        @Test
        void toResponse_OrderIdBlank_GeneratesUUID() {
            Order order = Order.builder()
                    .id("")
                    .shippingStreet("Rua Teste")
                    .shippingNumber("1")
                    .shippingNeighborhood("Test")
                    .shippingCity("Test")
                    .shippingState("TS")
                    .shippingZipCode("00000-000")
                    .build();

            OrderResponse result = mapper.toResponse(order);

            assertNotNull(result);
            assertNotNull(result.id());
        }

        @Test
        void toResponse_OrderIdNull_GeneratesUUID() {
            Order order = Order.builder()
                    .id(null)
                    .shippingStreet("Rua Teste")
                    .shippingNumber("1")
                    .shippingNeighborhood("Test")
                    .shippingCity("Test")
                    .shippingState("TS")
                    .shippingZipCode("00000-000")
                    .build();

            OrderResponse result = mapper.toResponse(order);

            assertNotNull(result);
            assertNotNull(result.id());
        }

        @Test
        void toResponse_ValidUUID_KeepsUUID() {
            UUID uuid = UUID.randomUUID();
            Order order = Order.builder()
                    .id(uuid.toString())
                    .shippingStreet("Rua Teste")
                    .shippingNumber("1")
                    .shippingNeighborhood("Test")
                    .shippingCity("Test")
                    .shippingState("TS")
                    .shippingZipCode("00000-000")
                    .build();

            OrderResponse result = mapper.toResponse(order);

            assertNotNull(result);
            assertEquals(uuid, result.id());
        }

        @ParameterizedTest
        @MethodSource("provideOrderScenarios")
        void toResponse_MappingScenarios(String description, Order order) {
            OrderResponse result = mapper.toResponse(order);

            if (order == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideOrderScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null order", null},
                    new Object[]{"T02: [CF] Order with all address fields", Order.builder()
                            .id(UUID.randomUUID().toString())
                            .shippingStreet("Rua Augusta")
                            .shippingNumber("100")
                            .shippingComplement("Sala 1")
                            .shippingNeighborhood("Consolação")
                            .shippingCity("São Paulo")
                            .shippingState("SP")
                            .shippingZipCode("01304-000")
                            .build()},
                    new Object[]{"T03: [BC] Order without optional fields", Order.builder()
                            .id(UUID.randomUUID().toString())
                            .shippingStreet("Rua X")
                            .shippingNumber("1")
                            .shippingNeighborhood("Y")
                            .shippingCity("Z")
                            .shippingState("YY")
                            .shippingZipCode("00000-000")
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("OrderMapper - toItemResponse Tests")
    class ToItemResponseTests {

        @Test
        void toItemResponse_NullItem_ReturnsNull() {
            OrderItemResponse result = mapper.toItemResponse(null);
            assertNull(result);
        }

        @Test
        void toItemResponse_CompleteItem_MapsAllFields() {
            UUID itemId = UUID.randomUUID();
            String productId = UUID.randomUUID().toString();

            OrderItem item = OrderItem.builder()
                    .id(itemId.toString())
                    .productId(productId)
                    .productName("Test Product")
                    .price(new BigDecimal("99.90"))
                    .quantity(2)
                    .productImage("https://example.com/image.jpg")
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals(UUID.fromString(productId), result.productId());
            assertEquals("Test Product", result.productName());
            assertEquals(new BigDecimal("99.90"), result.unitPrice());
            assertEquals(2, result.quantity());
            assertEquals(new BigDecimal("199.80"), result.totalPrice());
        }

        @Test
        void toItemResponse_NullPrice_ZeroTotal() {
            OrderItem item = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(UUID.randomUUID().toString())
                    .productName("Test")
                    .price(null)
                    .quantity(1)
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals(0, result.totalPrice().compareTo(BigDecimal.ZERO));
        }

        @Test
        void toItemResponse_NullQuantity_ZeroTotal() {
            OrderItem item = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(UUID.randomUUID().toString())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(null)
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals(0, result.totalPrice().compareTo(BigDecimal.ZERO));
        }

        @Test
        void toItemResponse_NullImage_ReturnsDefaultImage() {
            OrderItem item = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(UUID.randomUUID().toString())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .productImage(null)
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals("/images/default.png", result.productImage());
        }

        @Test
        void toItemResponse_EmptyImage_ReturnsDefaultImage() {
            OrderItem item = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(UUID.randomUUID().toString())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .productImage("")
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals("/images/default.png", result.productImage());
        }

        @Test
        void toItemResponse_HttpImage_KeepsImage() {
            OrderItem item = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(UUID.randomUUID().toString())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .productImage("https://cdn.example.com/image.jpg")
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals("https://cdn.example.com/image.jpg", result.productImage());
        }

        @Test
        void toItemResponse_SlashImage_KeepsImage() {
            OrderItem item = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(UUID.randomUUID().toString())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .productImage("/images/product.png")
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals("/images/product.png", result.productImage());
        }

        @Test
        void toItemResponse_LocalPathImage_PrefixesWithApi() {
            OrderItem item = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(UUID.randomUUID().toString())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .productImage("local-image.jpg")
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals("/api/local-media/local-image.jpg", result.productImage());
        }

        @Test
        void toItemResponse_CalculatesTotalPrice() {
            OrderItem item = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(UUID.randomUUID().toString())
                    .productName("Test Product")
                    .price(new BigDecimal("25.50"))
                    .quantity(4)
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals(new BigDecimal("102.00"), result.totalPrice());
        }

        @ParameterizedTest
        @MethodSource("provideItemScenarios")
        void toItemResponse_MappingScenarios(String description, OrderItem item) {
            OrderItemResponse result = mapper.toItemResponse(item);

            if (item == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideItemScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null item", null},
                    new Object[]{"T02: [CF] Item with all fields", OrderItem.builder()
                            .id(UUID.randomUUID().toString())
                            .productId(UUID.randomUUID().toString())
                            .productName("Complete Item")
                            .price(new BigDecimal("100.00"))
                            .quantity(3)
                            .productImage("https://example.com/img.jpg")
                            .build()},
                    new Object[]{"T03: [BC] Item with quantity 1", OrderItem.builder()
                            .id(UUID.randomUUID().toString())
                            .productId(UUID.randomUUID().toString())
                            .productName("Single Item")
                            .price(new BigDecimal("50.00"))
                            .quantity(1)
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("OrderMapper - Helper Methods Tests")
    class HelperMethodsTests {

        @Test
        void calculateTotalPrice_NullValues_ReturnsZero() {
            OrderItem item = OrderItem.builder()
                    .price(null)
                    .quantity(null)
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertEquals(0, result.totalPrice().compareTo(BigDecimal.ZERO));
        }

        @Test
        void calculateTotalPrice_ZeroPrice_ReturnsZero() {
            OrderItem item = OrderItem.builder()
                    .price(BigDecimal.ZERO)
                    .quantity(5)
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertEquals(0, result.totalPrice().compareTo(BigDecimal.ZERO));
        }

        @Test
        void calculateTotalPrice_ZeroQuantity_ReturnsZero() {
            OrderItem item = OrderItem.builder()
                    .price(new BigDecimal("10.00"))
                    .quantity(0)
                    .build();

            OrderItemResponse result = mapper.toItemResponse(item);

            assertEquals(0, result.totalPrice().compareTo(BigDecimal.ZERO));
        }
    }
}
