package com.atelie.ecommerce.api.catalog.product.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;
import com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.media.JpaMediaAssetRepository;

class ProductResponseMapperDDTTest {

    // Mock retorna Optional.empty() em findByStorageKey por padrão, então o id da
    // mídia resolvido fica null — não afeta as asserções de url/type/isMain abaixo.
    private final JpaMediaAssetRepository mediaAssetRepository =
            org.mockito.Mockito.mock(JpaMediaAssetRepository.class);
    private final ProductResponseMapper mapper = new ProductResponseMapper(mediaAssetRepository);

    @Nested
    @DisplayName("ProductResponseMapper - toResponse Tests")
    class ToResponseTests {

        @Test
        void toResponse_NullProduct_ReturnsNull() {
            ProductResponse result = mapper.toResponse(null);
            assertNull(result);
        }

        @Test
        void toResponse_ProductWithVariant_MapsAllFields() {
            UUID productId = UUID.randomUUID();
            UUID categoryId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();

            ProductVariant mainVariant = ProductVariant.builder()
                    .id(variantId)
                    .title("Test Product")
                    .description("Test Description")
                    .price(new BigDecimal("99.90"))
                    .originalPrice(new BigDecimal("129.90"))
                    .stock(10)
                    .weight(new BigDecimal("500"))
                    .height(new BigDecimal("20.0"))
                    .width(new BigDecimal("15.0"))
                    .length(new BigDecimal("10.0"))
                    .imageUrl("https://example.com/image.jpg")
                    .isMain(true)
                    .active(true)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            Product product = Product.builder()
                    .id(productId)
                    .title("Test Product")
                    .categoryId(categoryId)
                    .active(true)
                    .alertEnabled(true)
                    .parentVariantId(null)
                    .media(List.of(
                            ProductMedia.builder().url("https://example.com/image1.jpg").type("IMAGE").isMain(true).build(),
                            ProductMedia.builder().url("https://example.com/image2.jpg").type("IMAGE").isMain(false).build()
                    ))
                    .variants(List.of(mainVariant))
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            ProductResponse result = mapper.toResponse(product);

            assertNotNull(result);
            assertEquals(productId, result.getProductId());
            assertEquals("Test Product", result.getTitle());
            assertEquals("Test Description", result.getDescription());
            assertEquals(new BigDecimal("99.90"), result.getPrice());
            assertEquals(new BigDecimal("129.90"), result.getOriginalPrice());
            assertEquals(10, result.getStock());
            assertEquals(new BigDecimal("500"), result.getWeight());
            assertEquals(new BigDecimal("20.0"), result.getHeight());
            assertEquals(new BigDecimal("15.0"), result.getWidth());
            assertEquals(new BigDecimal("10.0"), result.getLength());
            assertEquals("https://example.com/image.jpg", result.getImageUrl());
            assertEquals(categoryId, result.getCategoryId());
            assertTrue(result.getActive());
            assertTrue(result.getAlertEnabled());
            assertNotNull(result.getCreatedAt());
            assertNotNull(result.getUpdatedAt());
        }

        @Test
        void toResponse_ProductWithNullMedia_EmptyList() {
            Product product = Product.builder()
                    .id(UUID.randomUUID())
                    .title("Test Product")
                    .media(null)
                    .variants(List.of(ProductVariant.builder()
                            .title("Test")
                            .isMain(true)
                            .build()))
                    .build();

            ProductResponse result = mapper.toResponse(product);

            assertNotNull(result);
            assertNotNull(result.getMedia());
            assertTrue(result.getMedia().isEmpty());
        }

        @Test
        void toResponse_ProductWithVariants_MapsVariants() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();

            ProductVariant variant = ProductVariant.builder()
                    .id(variantId)
                    .productId(productId)
                    .sku("SKU-001")
                    .gtin("1234567890123")
                    .title("Variant 1")
                    .description("Variant Description")
                    .price(new BigDecimal("89.90"))
                    .originalPrice(new BigDecimal("109.90"))
                    .stock(5)
                    .weight(new BigDecimal("400"))
                    .height(new BigDecimal("18.0"))
                    .width(new BigDecimal("14.0"))
                    .length(new BigDecimal("9.0"))
                    .color("Red")
                    .size("M")
                    .imageUrl("https://example.com/variant.jpg")
                    .media(List.of(ProductMedia.builder().url("https://example.com/variant1.jpg").type("IMAGE").isMain(true).build()))
                    .active(true)
                    .isMain(true)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            Product product = Product.builder()
                    .id(productId)
                    .title("Test Product")
                    .variants(List.of(variant))
                    .build();

            ProductResponse result = mapper.toResponse(product);

            assertNotNull(result);
            assertNotNull(result.getVariants());
            assertEquals(1, result.getVariants().size());
            assertEquals(variantId, result.getVariants().get(0).getVariantId());
            assertEquals("SKU-001", result.getVariants().get(0).getSkuCode());
            assertEquals("1234567890123", result.getVariants().get(0).getGtin());
            assertEquals("Variant 1", result.getVariants().get(0).getTitle());
            assertEquals(new BigDecimal("89.90"), result.getVariants().get(0).getPrice());
            assertEquals("Red", result.getVariants().get(0).getColor());
            assertEquals("M", result.getVariants().get(0).getSize());
            assertTrue(result.getVariants().get(0).getActive());
            assertTrue(result.getVariants().get(0).getIsMain());
        }

        @ParameterizedTest
        @MethodSource("provideProductScenarios")
        void toResponse_MappingScenarios(String description, Product product) {
            ProductResponse result = mapper.toResponse(product);

            if (product == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(product.getId(), result.getProductId());
            }
        }

        static Stream<Object[]> provideProductScenarios() {
            UUID productId = UUID.randomUUID();

            Product minimalProduct = Product.builder()
                    .id(productId)
                    .title("Minimal Product")
                    .variants(List.of(ProductVariant.builder()
                            .title("Minimal")
                            .isMain(true)
                            .build()))
                    .build();

            Product fullProduct = Product.builder()
                    .id(productId)
                    .title("Full Product")
                    .description("Full Description")
                    .categoryId(UUID.randomUUID())
                    .active(true)
                    .alertEnabled(false)
                    .media(List.of(
                            ProductMedia.builder().url("https://example.com/1.jpg").type("IMAGE").isMain(true).build(),
                            ProductMedia.builder().url("https://example.com/2.jpg").type("IMAGE").isMain(false).build(),
                            ProductMedia.builder().url("https://example.com/3.jpg").type("IMAGE").isMain(false).build()
                    ))
                    .variants(List.of(ProductVariant.builder()
                            .title("Full")
                            .price(new BigDecimal("150.00"))
                            .originalPrice(new BigDecimal("200.00"))
                            .stock(20)
                            .weight(new BigDecimal("1000"))
                            .height(new BigDecimal("30.0"))
                            .width(new BigDecimal("20.0"))
                            .length(new BigDecimal("15.0"))
                            .imageUrl("https://example.com/full.jpg")
                            .isMain(true)
                            .active(true)
                            .build()))
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            return Stream.of(
                    new Object[]{"T01: [CF] Null product", null},
                    new Object[]{"T02: [CF] Product with all fields", fullProduct},
                    new Object[]{"T03: [BC] Product with minimal fields", minimalProduct}
            );
        }
    }

    @Nested
    @DisplayName("ProductResponseMapper - toVariantResponse Tests")
    class ToVariantResponseTests {

        @Test
        void toVariantResponse_NullVariant_ReturnsNull() {
            ProductVariantResponse result = mapper.toVariantResponse(null);
            assertNull(result);
        }

        @Test
        void toVariantResponse_CompleteVariant_MapsAllFields() {
            UUID variantId = UUID.randomUUID();
            UUID productId = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();

            ProductVariant variant = ProductVariant.builder()
                    .id(variantId)
                    .productId(productId)
                    .sku("VAR-SKU-001")
                    .gtin("9876543210987")
                    .title("Product Variant")
                    .description("Variant Description")
                    .price(new BigDecimal("79.90"))
                    .originalPrice(new BigDecimal("99.90"))
                    .stock(8)
                    .weight(new BigDecimal("300"))
                    .height(new BigDecimal("15.0"))
                    .width(new BigDecimal("12.0"))
                    .length(new BigDecimal("8.0"))
                    .color("Blue")
                    .size("L")
                    .imageUrl("https://example.com/variant.png")
                    .media(List.of(
                            ProductMedia.builder().url("https://example.com/v1.png").type("IMAGE").isMain(true).build(),
                            ProductMedia.builder().url("https://example.com/v2.png").type("IMAGE").isMain(false).build()
                    ))
                    .active(true)
                    .isMain(false)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            ProductVariantResponse result = mapper.toVariantResponse(variant);

            assertNotNull(result);
            assertEquals(variantId, result.getVariantId());
            assertEquals(productId, result.getProductId());
            assertEquals("VAR-SKU-001", result.getSkuCode());
            assertEquals("9876543210987", result.getGtin());
            assertEquals("Product Variant", result.getTitle());
            assertEquals("Variant Description", result.getDescription());
            assertEquals(new BigDecimal("79.90"), result.getPrice());
            assertEquals(new BigDecimal("99.90"), result.getOriginalPrice());
            assertEquals(8, result.getStock());
            assertEquals(new BigDecimal("300"), result.getWeight());
            assertEquals(new BigDecimal("15.0"), result.getHeight());
            assertEquals(new BigDecimal("12.0"), result.getWidth());
            assertEquals(new BigDecimal("8.0"), result.getLength());
            assertEquals("Blue", result.getColor());
            assertEquals("L", result.getSize());
            assertEquals("https://example.com/variant.png", result.getImageUrl());
            assertTrue(result.getActive());
            assertFalse(result.getIsMain());
        }

        @Test
        void toVariantResponse_NullMedia_EmptyList() {
            ProductVariant variant = ProductVariant.builder()
                    .id(UUID.randomUUID())
                    .title("Test Variant")
                    .media(null)
                    .build();

            ProductVariantResponse result = mapper.toVariantResponse(variant);

            assertNotNull(result);
            assertNotNull(result.getMedia());
            assertTrue(result.getMedia().isEmpty());
        }

        @Test
        void toVariantResponse_VideoMedia_DetectsType() {
            ProductVariant variant = ProductVariant.builder()
                    .id(UUID.randomUUID())
                    .title("Video Variant")
                    .imageUrl("https://example.com/video.mp4")
                    .media(List.of(
                            ProductMedia.builder().url("https://example.com/video.mp4").type("VIDEO").isMain(true).build(),
                            ProductMedia.builder().url("https://example.com/photo.webm").type("IMAGE").isMain(false).build()
                    ))
                    .build();

            ProductVariantResponse result = mapper.toVariantResponse(variant);

            assertNotNull(result);
            assertNotNull(result.getMedia());
            assertTrue(result.getMedia().size() >= 2);
        }
    }

    @Nested
    @DisplayName("ProductResponseMapper - Media Type Detection Tests")
    class MediaTypeDetectionTests {

        @Test
        void buildMediaResponse_VideoExtension_DetectsVideo() {
            Product product = Product.builder()
                    .id(UUID.randomUUID())
                    .title("Video Product")
                    .variants(List.of(ProductVariant.builder()
                            .title("Video")
                            .imageUrl("https://example.com/video.mp4")
                            .isMain(true)
                            .build()))
                    .media(List.of(ProductMedia.builder().url("https://example.com/video.mp4").type("VIDEO").isMain(true).build()))
                    .build();

            ProductResponse result = mapper.toResponse(product);

            assertNotNull(result);
            assertNotNull(result.getMedia());
            assertEquals("VIDEO", result.getMedia().get(0).getType());
        }

        @Test
        void buildMediaResponse_ImageExtension_DetectsImage() {
            Product product = Product.builder()
                    .id(UUID.randomUUID())
                    .title("Image Product")
                    .variants(List.of(ProductVariant.builder()
                            .title("Image")
                            .imageUrl("https://example.com/photo.jpg")
                            .isMain(true)
                            .build()))
                    .media(List.of(
                            ProductMedia.builder().url("https://example.com/photo.jpg").type("IMAGE").isMain(true).build(),
                            ProductMedia.builder().url("https://example.com/photo.png").type("IMAGE").isMain(false).build()
                    ))
                    .build();

            ProductResponse result = mapper.toResponse(product);

            assertNotNull(result);
            assertNotNull(result.getMedia());
            assertTrue(result.getMedia().stream().allMatch(m -> "IMAGE".equals(m.getType())));
        }

        @Test
        void buildMediaResponse_MainImage_IsMainFlag() {
            Product product = Product.builder()
                    .id(UUID.randomUUID())
                    .title("Main Image Test")
                    .variants(List.of(ProductVariant.builder()
                            .title("Main")
                            .imageUrl("https://example.com/main.jpg")
                            .isMain(true)
                            .build()))
                    .media(List.of(
                            ProductMedia.builder().url("https://example.com/main.jpg").type("IMAGE").isMain(true).build(),
                            ProductMedia.builder().url("https://example.com/secondary.jpg").type("IMAGE").isMain(false).build()
                    ))
                    .build();

            ProductResponse result = mapper.toResponse(product);

            assertNotNull(result);
            assertNotNull(result.getMedia());
            assertTrue(result.getMedia().get(0).getIsMain());
            assertFalse(result.getMedia().get(1).getIsMain());
        }
    }
}
