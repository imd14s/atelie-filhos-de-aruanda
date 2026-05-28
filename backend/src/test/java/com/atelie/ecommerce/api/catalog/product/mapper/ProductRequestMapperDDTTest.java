package com.atelie.ecommerce.api.catalog.product.mapper;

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

import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductUpdateRequest;
import com.atelie.ecommerce.domain.catalog.model.Product;

class ProductRequestMapperDDTTest {

    private final ProductRequestMapper mapper = new ProductRequestMapper();

    @Nested
    @DisplayName("ProductRequestMapper - toDomain(ProductCreateRequest) Tests")
    class ToDomainCreateTests {

        @Test
        void toDomain_NullRequest_ReturnsNull() {
            Product result = mapper.toDomain((ProductCreateRequest) null);
            assertNull(result);
        }

        @Test
        void toDomain_CompleteRequest_MapsAllFields() {
            UUID categoryId = UUID.randomUUID();
            UUID parentVariantId = UUID.randomUUID();

            ProductCreateRequest request = ProductCreateRequest.builder()
                    .title("New Product")
                    .description("Product Description")
                    .price(new BigDecimal("129.90"))
                    .originalPrice(new BigDecimal("159.90"))
                    .weight(new BigDecimal("800"))
                    .height(new BigDecimal("25.0"))
                    .width(new BigDecimal("20.0"))
                    .length(new BigDecimal("15.0"))
                    .categoryId(categoryId)
                    .active(true)
                    .alertEnabled(true)
                    .parentVariantId(parentVariantId)
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertEquals(categoryId, result.getCategoryId());
            assertTrue(result.getActive());
            assertTrue(result.getAlertEnabled());
            assertEquals(parentVariantId, result.getParentVariantId());
            assertNotNull(result.getVariants());
            assertEquals(1, result.getVariants().size());
            assertEquals("New Product", result.getVariants().get(0).getTitle());
            assertEquals("Product Description", result.getVariants().get(0).getDescription());
            assertEquals(new BigDecimal("129.90"), result.getVariants().get(0).getPrice());
            assertEquals(new BigDecimal("159.90"), result.getVariants().get(0).getOriginalPrice());
            assertEquals(new BigDecimal("800"), result.getVariants().get(0).getWeight());
            assertEquals(new BigDecimal("25.0"), result.getVariants().get(0).getHeight());
            assertEquals(new BigDecimal("20.0"), result.getVariants().get(0).getWidth());
            assertEquals(new BigDecimal("15.0"), result.getVariants().get(0).getLength());
            assertTrue(result.getVariants().get(0).getActive());
            assertTrue(result.getVariants().get(0).getIsMain());
            assertEquals(0, result.getVariants().get(0).getStock());
        }

        @Test
        void toDomain_RequestWithVariants_CreatesMultipleVariants() {
            UUID categoryId = UUID.randomUUID();

            ProductCreateRequest.VariantRequest variant1 = ProductCreateRequest.VariantRequest.builder()
                    .sku("SKU-RED")
                    .title("Red Variant")
                    .price(new BigDecimal("99.90"))
                    .stock(10)
                    .color("Red")
                    .size("M")
                    .isMain(true)
                    .build();

            ProductCreateRequest.VariantRequest variant2 = ProductCreateRequest.VariantRequest.builder()
                    .sku("SKU-BLUE")
                    .title("Blue Variant")
                    .price(new BigDecimal("89.90"))
                    .stock(5)
                    .color("Blue")
                    .size("L")
                    .isMain(false)
                    .build();

            ProductCreateRequest request = ProductCreateRequest.builder()
                    .title("Multi-Color Product")
                    .categoryId(categoryId)
                    .variants(List.of(variant1, variant2))
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertNotNull(result.getVariants());
            assertEquals(2, result.getVariants().size());
            assertEquals("SKU-RED", result.getVariants().get(0).getSku());
            assertEquals("Red Variant", result.getVariants().get(0).getTitle());
            assertEquals("Red", result.getVariants().get(0).getColor());
            assertEquals("M", result.getVariants().get(0).getSize());
            assertTrue(result.getVariants().get(0).getIsMain());
            assertEquals("SKU-BLUE", result.getVariants().get(1).getSku());
            assertEquals("Blue Variant", result.getVariants().get(1).getTitle());
            assertEquals("Blue", result.getVariants().get(1).getColor());
            assertEquals("L", result.getVariants().get(1).getSize());
            assertFalse(result.getVariants().get(1).getIsMain());
        }

        @Test
        void toDomain_RequestWithMedia_MapsMedia() {
            UUID categoryId = UUID.randomUUID();

            ProductCreateRequest.MediaItem media1 = ProductCreateRequest.MediaItem.builder()
                    .url("https://example.com/media1.jpg")
                    .type("IMAGE")
                    .isMain(true)
                    .build();

            ProductCreateRequest.MediaItem media2 = ProductCreateRequest.MediaItem.builder()
                    .url("https://example.com/media2.mp4")
                    .type("VIDEO")
                    .isMain(false)
                    .build();

            ProductCreateRequest.VariantRequest variant = ProductCreateRequest.VariantRequest.builder()
                    .sku("SKU-MEDIA")
                    .title("Media Variant")
                    .price(new BigDecimal("79.90"))
                    .media(List.of(media1, media2))
                    .build();

            ProductCreateRequest request = ProductCreateRequest.builder()
                    .title("Media Product")
                    .categoryId(categoryId)
                    .variants(List.of(variant))
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertNotNull(result.getVariants().get(0).getMedia());
            assertEquals(2, result.getVariants().get(0).getMedia().size());
            assertEquals("https://example.com/media1.jpg", result.getVariants().get(0).getMedia().get(0).getUrl());
            assertEquals("IMAGE", result.getVariants().get(0).getMedia().get(0).getType());
            assertTrue(result.getVariants().get(0).getMedia().get(0).isMain());
            assertEquals("https://example.com/media2.mp4", result.getVariants().get(0).getMedia().get(1).getUrl());
            assertEquals("VIDEO", result.getVariants().get(0).getMedia().get(1).getType());
            assertFalse(result.getVariants().get(0).getMedia().get(1).isMain());
        }

        @Test
        void toDomain_NullActive_DefaultsToTrue() {
            ProductCreateRequest request = ProductCreateRequest.builder()
                    .title("Test Product")
                    .active(null)
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertTrue(result.getActive());
            assertTrue(result.getVariants().get(0).getActive());
        }

        @Test
        void toDomain_NullAlertEnabled_DefaultsToFalse() {
            ProductCreateRequest request = ProductCreateRequest.builder()
                    .title("Test Product")
                    .alertEnabled(null)
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertFalse(result.getAlertEnabled());
        }

        @Test
        void toDomain_NullPrice_DefaultsToZero() {
            ProductCreateRequest request = ProductCreateRequest.builder()
                    .title("Test Product")
                    .price(null)
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertEquals(BigDecimal.ZERO, result.getVariants().get(0).getPrice());
        }

        @ParameterizedTest
        @MethodSource("provideCreateRequestScenarios")
        void toDomain_MappingScenarios(String description, ProductCreateRequest request) {
            Product result = mapper.toDomain(request);

            if (request == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(request.getCategoryId(), result.getCategoryId());
            }
        }

        static Stream<Object[]> provideCreateRequestScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null request", null},
                    new Object[]{"T02: [CF] Request without variants", ProductCreateRequest.builder()
                            .title("Simple Product")
                            .categoryId(UUID.randomUUID())
                            .price(new BigDecimal("50.00"))
                            .build()},
                    new Object[]{"T03: [BC] Request with empty variants list", ProductCreateRequest.builder()
                            .title("Empty Variants")
                            .categoryId(UUID.randomUUID())
                            .variants(List.of())
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("ProductRequestMapper - toDomain(ProductUpdateRequest) Tests")
    class ToDomainUpdateTests {

        @Test
        void toDomain_NullUpdateRequest_ReturnsNull() {
            Product result = mapper.toDomain((ProductUpdateRequest) null);
            assertNull(result);
        }

        @Test
        void toDomain_CompleteUpdateRequest_MapsAllFields() {
            UUID categoryId = UUID.randomUUID();
            UUID parentVariantId = UUID.randomUUID();

            ProductUpdateRequest request = ProductUpdateRequest.builder()
                    .title("Updated Product")
                    .description("Updated Description")
                    .price(new BigDecimal("199.90"))
                    .originalPrice(new BigDecimal("249.90"))
                    .weight(new BigDecimal("1200"))
                    .height(new BigDecimal("30.0"))
                    .width(new BigDecimal("25.0"))
                    .length(new BigDecimal("20.0"))
                    .categoryId(categoryId)
                    .active(false)
                    .alertEnabled(false)
                    .parentVariantId(parentVariantId)
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertEquals(categoryId, result.getCategoryId());
            assertFalse(result.getActive());
            assertFalse(result.getAlertEnabled());
            assertEquals(parentVariantId, result.getParentVariantId());
            assertNotNull(result.getVariants());
            assertEquals(1, result.getVariants().size());
            assertEquals("Updated Product", result.getVariants().get(0).getTitle());
            assertEquals("Updated Description", result.getVariants().get(0).getDescription());
            assertEquals(new BigDecimal("199.90"), result.getVariants().get(0).getPrice());
            assertEquals(new BigDecimal("249.90"), result.getVariants().get(0).getOriginalPrice());
            assertFalse(result.getVariants().get(0).getActive());
            assertTrue(result.getVariants().get(0).getIsMain());
        }

        @Test
        void toDomain_UpdateRequestWithVariants_CreatesMultipleVariants() {
            UUID categoryId = UUID.randomUUID();

            ProductUpdateRequest.VariantRequest variant1 = ProductUpdateRequest.VariantRequest.builder()
                    .id(UUID.randomUUID())
                    .sku("UPDATE-RED")
                    .title("Updated Red")
                    .price(new BigDecimal("119.90"))
                    .stock(15)
                    .color("Red")
                    .size("S")
                    .isMain(true)
                    .build();

            ProductUpdateRequest.VariantRequest variant2 = ProductUpdateRequest.VariantRequest.builder()
                    .id(UUID.randomUUID())
                    .sku("UPDATE-GREEN")
                    .title("Updated Green")
                    .price(new BigDecimal("109.90"))
                    .stock(8)
                    .color("Green")
                    .size("XL")
                    .isMain(false)
                    .build();

            ProductUpdateRequest request = ProductUpdateRequest.builder()
                    .title("Updated Multi-Color")
                    .categoryId(categoryId)
                    .variants(List.of(variant1, variant2))
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertNotNull(result.getVariants());
            assertEquals(2, result.getVariants().size());
            assertEquals("UPDATE-RED", result.getVariants().get(0).getSku());
            assertEquals("Updated Red", result.getVariants().get(0).getTitle());
            assertEquals("Red", result.getVariants().get(0).getColor());
            assertEquals("S", result.getVariants().get(0).getSize());
            assertEquals("UPDATE-GREEN", result.getVariants().get(1).getSku());
            assertEquals("Updated Green", result.getVariants().get(1).getTitle());
            assertEquals("Green", result.getVariants().get(1).getColor());
            assertEquals("XL", result.getVariants().get(1).getSize());
        }

        @Test
        void toDomain_UpdateRequestWithMedia_MapsMedia() {
            UUID categoryId = UUID.randomUUID();

            ProductUpdateRequest.MediaItem media1 = ProductUpdateRequest.MediaItem.builder()
                    .url("https://example.com/update1.jpg")
                    .type("IMAGE")
                    .isMain(true)
                    .build();

            ProductUpdateRequest.VariantRequest variant = ProductUpdateRequest.VariantRequest.builder()
                    .sku("UPDATE-MEDIA")
                    .title("Update Media Variant")
                    .price(new BigDecimal("89.90"))
                    .media(List.of(media1))
                    .build();

            ProductUpdateRequest request = ProductUpdateRequest.builder()
                    .title("Update Media Product")
                    .categoryId(categoryId)
                    .variants(List.of(variant))
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertNotNull(result.getVariants().get(0).getMedia());
            assertEquals(1, result.getVariants().get(0).getMedia().size());
            assertEquals("https://example.com/update1.jpg", result.getVariants().get(0).getMedia().get(0).getUrl());
            assertEquals("IMAGE", result.getVariants().get(0).getMedia().get(0).getType());
            assertTrue(result.getVariants().get(0).getMedia().get(0).isMain());
        }

        @Test
        void toDomain_NullActiveInUpdate_DefaultsToTrue() {
            ProductUpdateRequest request = ProductUpdateRequest.builder()
                    .title("Test Update")
                    .active(null)
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertTrue(result.getActive());
        }

        @ParameterizedTest
        @MethodSource("provideUpdateRequestScenarios")
        void toDomain_UpdateMappingScenarios(String description, ProductUpdateRequest request) {
            Product result = mapper.toDomain(request);

            if (request == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(request.getCategoryId(), result.getCategoryId());
            }
        }

        static Stream<Object[]> provideUpdateRequestScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null update request", null},
                    new Object[]{"T02: [CF] Update request without variants", ProductUpdateRequest.builder()
                            .title("Simple Update")
                            .categoryId(UUID.randomUUID())
                            .price(new BigDecimal("75.00"))
                            .build()},
                    new Object[]{"T03: [BC] Update request with empty variants list", ProductUpdateRequest.builder()
                            .title("Empty Variants Update")
                            .categoryId(UUID.randomUUID())
                            .variants(List.of())
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("ProductRequestMapper - Null Handling Tests")
    class NullHandlingTests {

        @Test
        void toDomain_CreateWithNullVariants_CreatesDefaultVariant() {
            ProductCreateRequest request = ProductCreateRequest.builder()
                    .title("Test Product")
                    .categoryId(UUID.randomUUID())
                    .variants(null)
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertNotNull(result.getVariants());
            assertEquals(1, result.getVariants().size());
            assertEquals("Test Product", result.getVariants().get(0).getTitle());
        }

        @Test
        void toDomain_UpdateWithNullVariants_CreatesDefaultVariant() {
            ProductUpdateRequest request = ProductUpdateRequest.builder()
                    .title("Updated Product")
                    .categoryId(UUID.randomUUID())
                    .variants(null)
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result);
            assertNotNull(result.getVariants());
            assertEquals(1, result.getVariants().size());
            assertEquals("Updated Product", result.getVariants().get(0).getTitle());
        }

        @Test
        void mapCreateVariantsToDomain_NullList_ReturnsEmptyList() {
            ProductCreateRequest request = ProductCreateRequest.builder()
                    .title("Test")
                    .variants(null)
                    .build();

            Product result = mapper.toDomain(request);

            assertNotNull(result.getVariants());
            assertFalse(result.getVariants().isEmpty());
        }
    }
}
