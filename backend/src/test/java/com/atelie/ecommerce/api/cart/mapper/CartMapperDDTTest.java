package com.atelie.ecommerce.api.cart.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;

import com.atelie.ecommerce.application.dto.cart.CartItemResponseDTO;
import com.atelie.ecommerce.application.dto.cart.CartResponseDTO;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;

class CartMapperDDTTest {

    private final CartMapper mapper = Mappers.getMapper(CartMapper.class);

    @Nested
    @DisplayName("CartMapper - toResponse Tests")
    class ToResponseTests {

        @Test
        void toResponse_NullCart_ReturnsNull() {
            CartResponseDTO result = mapper.toResponse(null);
            assertNull(result);
        }

        @Test
        void toResponse_CompleteCart_MapsAllFields() {
            UUID cartId = UUID.randomUUID();
            String userId = UUID.randomUUID().toString();

            CartItem item1 = CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .productName("Product 1")
                    .price(new BigDecimal("50.00"))
                    .quantity(2)
                    .imageUrl("https://example.com/p1.jpg")
                    .build();

            CartItem item2 = CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .productName("Product 2")
                    .price(new BigDecimal("30.00"))
                    .quantity(3)
                    .imageUrl("https://example.com/p2.jpg")
                    .build();

            Cart cart = Cart.builder()
                    .cartId(cartId)
                    .userId(UUID.fromString(userId))
                    .items(List.of(item1, item2))
                    .build();

            CartResponseDTO result = mapper.toResponse(cart);

            assertNotNull(result);
            assertEquals(cartId, result.id());
            assertNotNull(result.items());
            assertEquals(2, result.items().size());
        }

        @Test
        void toResponse_EmptyCart_ReturnsEmptyList() {
            Cart cart = Cart.builder()
                    .cartId(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .items(List.of())
                    .build();

            CartResponseDTO result = mapper.toResponse(cart);

            assertNotNull(result);
            assertNotNull(result.items());
            assertTrue(result.items().isEmpty());
        }

        @Test
        void toResponse_NullItems_ReturnsEmptyList() {
            Cart cart = Cart.builder()
                    .cartId(UUID.randomUUID())
                    .userId(UUID.randomUUID())
                    .items(null)
                    .build();

            CartResponseDTO result = mapper.toResponse(cart);

            assertNotNull(result);
            assertNotNull(result.items());
            assertTrue(result.items().isEmpty());
        }

        @ParameterizedTest
        @MethodSource("provideCartScenarios")
        void toResponse_MappingScenarios(String description, Cart cart) {
            CartResponseDTO result = mapper.toResponse(cart);

            if (cart == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideCartScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null cart", null},
                    new Object[]{"T02: [CF] Cart with multiple items", Cart.builder()
                            .cartId(UUID.randomUUID())
                            .userId(UUID.randomUUID())
                            .items(List.of(
                                    CartItem.builder()
                                            .id(UUID.randomUUID())
                                            .productId(UUID.randomUUID())
                                            .productName("Item 1")
                                            .price(new BigDecimal("100.00"))
                                            .quantity(1)
                                            .build(),
                                    CartItem.builder()
                                            .id(UUID.randomUUID())
                                            .productId(UUID.randomUUID())
                                            .productName("Item 2")
                                            .price(new BigDecimal("200.00"))
                                            .quantity(2)
                                            .build()
                            ))
                            .build()},
                    new Object[]{"T03: [BC] Empty cart", Cart.builder()
                            .cartId(UUID.randomUUID())
                            .userId(UUID.randomUUID())
                            .items(List.of())
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("CartMapper - toItemResponse Tests")
    class ToItemResponseTests {

        @Test
        void toItemResponse_NullItem_ReturnsNull() {
            CartItemResponseDTO result = mapper.toItemResponse(null);
            assertNull(result);
        }

        @Test
        void toItemResponse_CompleteItem_MapsAllFields() {
            String itemId = UUID.randomUUID().toString();
            String productId = UUID.randomUUID().toString();
            UUID variantId = UUID.randomUUID();

            CartItem item = CartItem.builder()
                    .id(UUID.fromString(itemId))
                    .productId(UUID.fromString(productId))
                    .variantId(variantId)
                    .productName("Test Product")
                    .price(new BigDecimal("75.50"))
                    .quantity(3)
                    .imageUrl("https://example.com/test.jpg")
                    .build();

            CartItemResponseDTO result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals(UUID.fromString(productId), result.id());
            assertEquals(variantId.toString(), result.variantId());
            assertEquals("Test Product", result.name());
            assertEquals(new BigDecimal("75.50"), result.price());
            assertEquals(3, result.quantity());
            assertNotNull(result.images());
            assertEquals(1, result.images().size());
            assertEquals("https://example.com/test.jpg", result.images().get(0));
        }

        @Test
        void toItemResponse_NullVariantId_EmptyString() {
            CartItem item = CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .variantId(null)
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .imageUrl("https://example.com/test.jpg")
                    .build();

            CartItemResponseDTO result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals("", result.variantId());
        }

        @Test
        void toItemResponse_NullImageUrl_EmptyList() {
            CartItem item = CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .imageUrl(null)
                    .build();

            CartItemResponseDTO result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertNotNull(result.images());
            assertTrue(result.images().isEmpty());
        }

        @Test
        void toItemResponse_EmptyImageUrl_EmptyList() {
            CartItem item = CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .imageUrl("")
                    .build();

            CartItemResponseDTO result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertNotNull(result.images());
            assertTrue(result.images().isEmpty());
        }

        @Test
        void toItemResponse_BlankImageUrl_EmptyList() {
            CartItem item = CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .imageUrl("   ")
                    .build();

            CartItemResponseDTO result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertNotNull(result.images());
            assertTrue(result.images().isEmpty());
        }

        @Test
        void toItemResponse_ValidImageUrl_SingleItemList() {
            CartItem item = CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .productName("Test")
                    .price(new BigDecimal("50.00"))
                    .quantity(1)
                    .imageUrl("https://cdn.example.com/product.jpg")
                    .build();

            CartItemResponseDTO result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertNotNull(result.images());
            assertEquals(1, result.images().size());
            assertEquals("https://cdn.example.com/product.jpg", result.images().get(0));
        }

        @ParameterizedTest
        @MethodSource("provideItemScenarios")
        void toItemResponse_MappingScenarios(String description, CartItem item) {
            CartItemResponseDTO result = mapper.toItemResponse(item);

            if (item == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideItemScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null item", null},
                    new Object[]{"T02: [CF] Item with all fields", CartItem.builder()
                            .id(UUID.randomUUID())
                            .productId(UUID.randomUUID())
                            .variantId(UUID.randomUUID())
                            .productName("Full Item")
                            .price(new BigDecimal("150.00"))
                            .quantity(2)
                            .imageUrl("https://example.com/full.jpg")
                            .build()},
                    new Object[]{"T03: [BC] Item without optional fields", CartItem.builder()
                            .id(UUID.randomUUID())
                            .productId(UUID.randomUUID())
                            .productName("Minimal Item")
                            .price(new BigDecimal("25.00"))
                            .quantity(1)
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("CartMapper - mapImagesFromUrl Tests")
    class MapImagesFromUrlTests {

        @Test
        void mapImagesFromUrl_NullUrl_ReturnsEmptyList() {
            List<String> result = mapper.toItemResponse(CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .imageUrl(null)
                    .build()).images();

            assertTrue(result.isEmpty());
        }

        @Test
        void mapImagesFromUrl_EmptyUrl_ReturnsEmptyList() {
            List<String> result = mapper.toItemResponse(CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .imageUrl("")
                    .build()).images();

            assertTrue(result.isEmpty());
        }

        @Test
        void mapImagesFromUrl_ValidUrl_ReturnsSingleItemList() {
            List<String> result = mapper.toItemResponse(CartItem.builder()
                    .id(UUID.randomUUID())
                    .productId(UUID.randomUUID())
                    .imageUrl("https://example.com/image.png")
                    .build()).images();

            assertEquals(1, result.size());
            assertEquals("https://example.com/image.png", result.get(0));
        }
    }
}
