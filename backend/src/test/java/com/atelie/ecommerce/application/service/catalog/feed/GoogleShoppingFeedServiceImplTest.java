package com.atelie.ecommerce.application.service.catalog.feed;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

/**
 * DDT tests for GoogleShoppingFeedServiceImpl.
 * Covers: [CF] Happy Path, [FE] Empty/Error, [BC] Boundary, [SI] Security.
 * Follows data-driven methodology with manual constructor injection (no @InjectMocks).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] GoogleShoppingFeedServiceImpl - Data-Driven Tests")
class GoogleShoppingFeedServiceImplTest {

    @Mock
    private ProductGateway productGateway;

    private GoogleShoppingFeedProperties feedProperties;

    private GoogleShoppingFeedServiceImpl feedService;

    private static final String BASE_URL = "https://mundodearuanda.com.br";
    private static final String BRAND = "Ateliê Filhos de Aruanda";
    private static final String STORE_NAME = "Ateliê Filhos de Aruanda";
    private static final String STORE_DESCRIPTION = "Artigos religiosos e artesanais";
    private static final String DEFAULT_CATEGORY_ID = "5144";
    private static final String VARIANT_SLUG = "vela-de-7-dias-branco-grande";

    @BeforeEach
    void setUp() {
        feedProperties = new GoogleShoppingFeedProperties();
        feedProperties.setBaseUrl(BASE_URL);
        feedProperties.setBrand(BRAND);
        feedProperties.setStoreName(STORE_NAME);
        feedProperties.setStoreDescription(STORE_DESCRIPTION);
        feedProperties.setDefaultCategoryId(DEFAULT_CATEGORY_ID);
        feedService = new GoogleShoppingFeedServiceImpl(productGateway, feedProperties);
    }

    // ==================== HELPER METHODS ====================

    /**
     * Creates a product with one active variant and standard test data.
     * @param productId the product UUID
     * @param variantId the variant UUID
     * @return a Product with one active main variant
     */
    private Product createProductWithVariant(UUID productId, UUID variantId) {
        ProductVariant variant = ProductVariant.builder()
                .id(variantId)
                .productId(productId)
                .title("Vela de 7 Dias")
                .slug(VARIANT_SLUG)
                .description("Vela aromática de 7 dias")
                .price(new BigDecimal("29.90"))
                .originalPrice(null)
                .stock(10)
                .sku("VELA-7D-001")
                .gtin(null)
                .color("Branco")
                .size("Grande")
                .active(true)
                .isMain(true)
                .imageUrl("https://cdn.example.com/vela.jpg")
                .build();

        return Product.builder()
                .id(productId)
                .title("Vela de 7 Dias")
                .active(true)
                .variants(List.of(variant))
                .media(List.of(
                        ProductMedia.builder().url("https://cdn.example.com/vela.jpg").type("IMAGE").isMain(true).build(),
                        ProductMedia.builder().url("https://cdn.example.com/vela2.jpg").type("IMAGE").isMain(false).build()
                ))
                .build();
    }

    /**
     * Creates an empty page of products (no active products).
     * @return an empty Page of Product
     */
    private Page<Product> emptyPage() {
        return new PageImpl<>(Collections.emptyList());
    }

    // ==================== [CF] CAMINHO FELIZ ====================

    @Nested
    @DisplayName("[CF] Caminho Feliz")
    class HappyPathBatch {

        /**
         * [CF01] Feed with 1 active product + 1 variant generates valid XML.
         * Expects: XML contains rss, channel, one item with correct fields.
         */
        @Test
        @DisplayName("CF01: Feed with 1 active product + 1 variant produces valid XML")
        void generateFeed_OneProductOneVariant_ValidXml() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            Product product = createProductWithVariant(productId, variantId);
            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertTrue(result.startsWith("<?xml"), "XML must start with <?xml declaration");
            assertTrue(result.contains("<rss"), "XML must contain <rss root element");
            assertTrue(result.contains("<channel>"), "XML must contain <channel>");
            assertTrue(result.contains("<title>" + STORE_NAME + "</title>"), "Channel title must match store name");
            assertTrue(result.contains("<link>" + BASE_URL + "</link>"), "Channel link must match base URL");
            assertTrue(result.contains("<item>"), "XML must contain at least one <item>");
            assertTrue(result.contains("<g:id>" + variantId + "</g:id>"), "Item id must be variant UUID");
            assertTrue(result.contains("<g:title>Vela de 7 Dias</g:title>"), "Item title must match variant title");
            assertTrue(result.contains("<g:condition>new</g:condition>"), "Condition must be 'new'");
            assertTrue(result.contains("<g:brand>" + BRAND + "</g:brand>"), "Brand must match config");
            assertTrue(result.contains("<g:google_product_category>" + DEFAULT_CATEGORY_ID + "</g:google_product_category>"),
                    "Category must match default");
            assertTrue(result.contains(BASE_URL + "/produto/" + VARIANT_SLUG),
                    "Link must follow the public /produto/{variantSlug} pattern used by the store");
            assertTrue(result.contains("<g:image_link>https://cdn.example.com/vela.jpg</g:image_link>"),
                    "Image link must be the main (cover) image");
            assertTrue(result.contains("<g:shipping>"), "Item must contain shipping block");
            assertTrue(result.contains("<g:country>BR</g:country>"), "Shipping country must be BR");
            assertTrue(result.contains("<g:service>Frete</g:service>"), "Shipping service must be 'Frete'");
            assertTrue(result.contains("<g:price>15.00 BRL</g:price>"), "Shipping price must be 15.00 BRL");
        }

        /**
         * [CF02] Product with 2 variants generates 2 items with same item_group_id.
         * Expects: two <item> elements, both sharing the same <g:item_group_id>.
         */
        @Test
        @DisplayName("CF02: Product with 2 variants generates 2 items with same item_group_id")
        void generateFeed_TwoVariants_TwoItemsSameGroupId() {
            UUID productId = UUID.randomUUID();
            UUID variantId1 = UUID.randomUUID();
            UUID variantId2 = UUID.randomUUID();

            ProductVariant variant1 = ProductVariant.builder()
                    .id(variantId1).productId(productId).title("Vela Branca")
                    .price(new BigDecimal("29.90")).stock(5).sku("VELA-BRANCA")
                    .active(true).isMain(true).build();
            ProductVariant variant2 = ProductVariant.builder()
                    .id(variantId2).productId(productId).title("Vela Vermelha")
                    .price(new BigDecimal("34.90")).stock(3).sku("VELA-VERMELHA")
                    .active(true).isMain(false).build();

            Product product = Product.builder()
                    .id(productId).title("Velas").active(true)
                    .variants(List.of(variant1, variant2))
                    .media(List.of(ProductMedia.builder().url("https://cdn.example.com/vela.jpg").type("IMAGE").isMain(true).build()))
                    .build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            int itemCount = countOccurrences(result, "<item>");
            assertEquals(2, itemCount, "Must have 2 <item> elements for 2 variants");
            assertTrue(result.contains("<g:item_group_id>" + productId + "</g:item_group_id>"),
                    "Both items must share the same item_group_id (product UUID)");
            assertTrue(result.contains("<g:id>" + variantId1 + "</g:id>"), "First variant id present");
            assertTrue(result.contains("<g:id>" + variantId2 + "</g:id>"), "Second variant id present");
        }

        /**
         * [CF03] Variant without GTIN sets identifier_exists to FALSE.
         * Expects: g:identifier_exists is FALSE when gtin is null.
         */
        @Test
        @DisplayName("CF03: Variant without GTIN sets identifier_exists to FALSE")
        void generateFeed_NoGtin_IdentifierExistsFalse() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId).title("Item sem GTIN")
                    .price(new BigDecimal("15.00")).stock(1).sku("SKU-001")
                    .gtin(null).active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant)).build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertTrue(result.contains("<g:identifier_exists>no</g:identifier_exists>"),
                    "identifier_exists must be 'no' (lowercase) when GTIN is null, per Google spec");
        }

        /**
         * [CF04] Variant with GTIN sets identifier_exists to TRUE.
         * Expects: g:identifier_exists is TRUE when gtin is populated.
         */
        @Test
        @DisplayName("CF04: Variant with GTIN sets identifier_exists to TRUE")
        void generateFeed_WithGtin_IdentifierExistsTrue() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId).title("Item com GTIN")
                    .price(new BigDecimal("15.00")).stock(1).sku("SKU-002")
                    .gtin("2000000000001").active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant)).build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertTrue(result.contains("<g:gtin>2000000000001</g:gtin>"), "GTIN must be present");
            assertTrue(result.contains("<g:identifier_exists>yes</g:identifier_exists>"),
                    "identifier_exists must be 'yes' (lowercase) when GTIN is present, per Google spec");
        }

        /**
         * [CF05] Product with discount includes sale_price.
         * Expects: g:sale_price present when originalPrice > price.
         */
        @Test
        @DisplayName("CF05: Product with discount includes sale_price")
        void generateFeed_WithDiscount_SalePricePresent() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId).title("Item em Promoção")
                    .price(new BigDecimal("25.00")).originalPrice(new BigDecimal("40.00"))
                    .stock(5).sku("PROMO-001").active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant)).build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertTrue(result.contains("<g:price>40.00 BRL</g:price>"), "g:price must be the original (higher) price per Google Shopping spec");
            assertTrue(result.contains("<g:sale_price>25.00 BRL</g:sale_price>"),
                    "g:sale_price must be the discounted (lower) price per Google Shopping spec");
        }

        /**
         * [CF06] Product without discount omits sale_price.
         * Expects: g:sale_price absent when originalPrice is null.
         */
        @Test
        @DisplayName("CF06: Product without discount omits sale_price")
        void generateFeed_NoDiscount_SalePriceAbsent() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId).title("Item sem desconto")
                    .price(new BigDecimal("50.00")).originalPrice(null)
                    .stock(5).sku("FULL-001").active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant)).build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertTrue(result.contains("<g:price>50.00 BRL</g:price>"), "Price must be present");
            assertFalse(result.contains("sale_price"), "Sale price must be absent when originalPrice is null");
        }
    }

    // ==================== [FE] FLUXO VAZIO / ERRO ====================

    @Nested
    @DisplayName("[FE] Fluxo Vazio / Erro")
    class EmptyFlowBatch {

        /**
         * [FE01] No active products produces feed with channel but no items.
         * Expects: valid XML with channel metadata but zero <item> elements.
         */
        @Test
        @DisplayName("FE01: No active products produces feed with channel but no items")
        void generateFeed_NoActiveProducts_ChannelOnlyNoItems() {
            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(emptyPage());

            String result = feedService.generateFeed();

            assertTrue(result.contains("<channel>"), "Must have channel element");
            assertTrue(result.contains("<title>" + STORE_NAME + "</title>"), "Channel title present");
            assertFalse(result.contains("<item>"), "Must NOT have any <item> elements");
        }

        /**
         * [FE02] Inactive variant does NOT appear in feed.
         * Expects: only active variants generate <item> elements.
         */
        @Test
        @DisplayName("FE02: Inactive variant does NOT appear in feed")
        void generateFeed_InactiveVariant_NotInFeed() {
            UUID productId = UUID.randomUUID();
            UUID activeVariantId = UUID.randomUUID();
            UUID inactiveVariantId = UUID.randomUUID();

            ProductVariant activeVariant = ProductVariant.builder()
                    .id(activeVariantId).productId(productId).title("Ativa")
                    .price(new BigDecimal("10.00")).stock(5).sku("ATIVA-001")
                    .active(true).isMain(true).build();
            ProductVariant inactiveVariant = ProductVariant.builder()
                    .id(inactiveVariantId).productId(productId).title("Inativa")
                    .price(new BigDecimal("20.00")).stock(0).sku("INATIVA-001")
                    .active(false).isMain(false).build();

            Product product = Product.builder()
                    .id(productId).active(true)
                    .variants(List.of(activeVariant, inactiveVariant))
                    .build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertTrue(result.contains("<g:id>" + activeVariantId + "</g:id>"), "Active variant must be in feed");
            assertFalse(result.contains("<g:id>" + inactiveVariantId + "</g:id>"), "Inactive variant must NOT be in feed");
        }
    }

    // ==================== [BC] BOUNDARY / CASOS LIMITE ====================

    @Nested
    @DisplayName("[BC] Boundary / Casos Limite")
    class BoundaryBatch {

        /**
         * [BC01] HTML in description is stripped to plain text.
         * Expects: "<p>Texto <b>bold</b></p>" becomes "Texto bold" (no HTML tags).
         */
        @Test
        @DisplayName("BC01: HTML in description is stripped to plain text")
        void generateFeed_HtmlDescription_StrippedToPlainText() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId).title("Produto HTML")
                    .description("<p>Texto <b>bold</b></p>")
                    .price(new BigDecimal("10.00")).stock(1).sku("HTML-001")
                    .active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant)).build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertTrue(result.contains("Texto bold"), "HTML must be stripped, leaving plain text");
            assertFalse(result.contains("<p>"), "No <p> tags should remain in description");
            assertFalse(result.contains("<b>"), "No <b> tags should remain in description");
        }

        /**
         * [BC02] Stock zero sets availability to out_of_stock.
         * Expects: g:availability is "out of stock" when stock = 0.
         */
        @Test
        @DisplayName("BC02: Stock zero sets availability to out_of_stock")
        void generateFeed_ZeroStock_OutOfStock() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId).title("Sem estoque")
                    .price(new BigDecimal("10.00")).stock(0).sku("ZERO-001")
                    .active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant)).build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertTrue(result.contains("<g:availability>out_of_stock</g:availability>"),
                    "Availability must be 'out_of_stock' (underscored) when stock is 0, per Google spec");
        }

        /**
         * [BC04] Multiple non-main media generate one <g:additional_image_link> element per URL.
         * Expects: repeated elements, NOT a single comma-separated value. Capped at 10 per Google spec.
         */
        @Test
        @DisplayName("BC04: additional_image_link is one element per URL (not comma-separated)")
        void generateFeed_MultipleMedia_RepeatedAdditionalImageLinkElements() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId).title("Produto com várias fotos")
                    .price(new BigDecimal("10.00")).stock(1).sku("MULTI-IMG")
                    .active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant))
                    .media(List.of(
                            ProductMedia.builder().url("https://cdn.example.com/main.jpg").type("IMAGE").isMain(true).build(),
                            ProductMedia.builder().url("https://cdn.example.com/extra1.jpg").type("IMAGE").isMain(false).build(),
                            ProductMedia.builder().url("https://cdn.example.com/extra2.jpg").type("IMAGE").isMain(false).build()
                    ))
                    .build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            int additionalImageCount = countOccurrences(result, "<g:additional_image_link>");
            assertEquals(2, additionalImageCount, "Must have one element per non-main image (2), not comma-separated");
            assertTrue(result.contains("<g:additional_image_link>https://cdn.example.com/extra1.jpg</g:additional_image_link>"),
                    "First extra image must be its own element");
            assertTrue(result.contains("<g:additional_image_link>https://cdn.example.com/extra2.jpg</g:additional_image_link>"),
                    "Second extra image must be its own element");
            assertFalse(result.contains(","), "URLs must not be joined by commas");
        }

        /**
         * [BC03] Stock positive sets availability to in_stock.
         * Expects: g:availability is "in_stock" when stock > 0.
         */
        @Test
        @DisplayName("BC03: Stock positive sets availability to in_stock")
        void generateFeed_PositiveStock_InStock() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId).title("Com estoque")
                    .price(new BigDecimal("10.00")).stock(5).sku("STOCK-001")
                    .active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant)).build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertTrue(result.contains("<g:availability>in_stock</g:availability>"),
                    "Availability must be 'in_stock' (underscored) when stock > 0, per Google spec");
        }
    }

    // ==================== [SI] SEGURANÇA / INJECTION ====================

    @Nested
    @DisplayName("[SI] Segurança / Injection")
    class SecurityBatch {

        /**
         * [SI01] XSS in title is sanitized in XML (characters escaped).
         * Expects: script tags in title are escaped, not executed.
         */
        @Test
        @DisplayName("SI01: XSS in title is sanitized in XML output")
        void generateFeed_XssInTitle_SanitizedInXml() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId)
                    .title("<script>alert('xss')</script>Produto")
                    .price(new BigDecimal("10.00")).stock(1).sku("XSS-TITLE")
                    .active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant)).build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertFalse(result.contains("<script>"), "Raw script tags must not appear in XML");
            assertTrue(result.contains("&lt;script"), "Script tags must be XML-escaped");
        }

        /**
         * [SI02] XSS in description — malicious tags removed by Jsoup.
         * Expects: <img onerror=...> tags are stripped from description.
         */
        @Test
        @DisplayName("SI02: XSS in description — malicious tags removed by Jsoup")
        void generateFeed_XssInDescription_MaliciousTagsRemoved() {
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            ProductVariant variant = ProductVariant.builder()
                    .id(variantId).productId(productId).title("Produto Seguro")
                    .description("<img src=x onerror=alert(1)>Descrição segura")
                    .price(new BigDecimal("10.00")).stock(1).sku("XSS-DESC")
                    .active(true).isMain(true).build();
            Product product = Product.builder()
                    .id(productId).active(true).variants(List.of(variant)).build();

            when(productGateway.findByActiveTrue(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(product)));

            String result = feedService.generateFeed();

            assertFalse(result.contains("onerror"), "onerror attribute must be removed");
            assertFalse(result.contains("<img"), "img tags must be removed by Jsoup Safelist.none()");
        }
    }

    // ==================== UTILITY ====================

    /**
     * Counts non-overlapping occurrences of a substring in a string.
     * @param data the string to search in
     * @param substring the substring to count
     * @return the number of non-overlapping occurrences
     */
    private int countOccurrences(String data, String substring) {
        int count = 0;
        int index = 0;
        while ((index = data.indexOf(substring, index)) != -1) {
            count++;
            index += substring.length();
        }
        return count;
    }
}
