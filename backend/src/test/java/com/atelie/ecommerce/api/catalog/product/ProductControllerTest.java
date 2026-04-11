package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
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
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
public class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    private UUID categoryId;

    @BeforeEach
    void setUp() {
        categoryId = UUID.randomUUID();
    }

    private ProductCreateRequest createBaseCreateRequest(String title) {
        return ProductCreateRequest.builder()
                .name(title)
                .description(title + " Description")
                .price(BigDecimal.valueOf(100.0))
                .weight(BigDecimal.valueOf(0.5))
                .height(BigDecimal.valueOf(10.0))
                .width(BigDecimal.valueOf(15.0))
                .length(BigDecimal.valueOf(20.0))
                .categoryId(categoryId)
                .active(true)
                .variants(List.of(
                        ProductCreateRequest.VariantRequest.builder()
                                .name(title + " - Main")
                                .description(title + " Description")
                                .sku("SKU-" + UUID.randomUUID().toString().substring(0, 8))
                                .price(BigDecimal.valueOf(100.0))
                                .stock(10)
                                .weight(BigDecimal.valueOf(0.5))
                                .height(BigDecimal.valueOf(10.0))
                                .width(BigDecimal.valueOf(15.0))
                                .length(BigDecimal.valueOf(20.0))
                                .isMain(true)
                                .build()
                ))
                .build();
    }

    @DisplayName("DDT: Busca de Catálogo - Matriz de Filtros")
    @ParameterizedTest(name = "{0}: q={1}, cat={2}, mkt={3}")
    @MethodSource("provideSearchFilters")
    void getAllProducts_DDT(String scenario, String q, UUID catId, String mkt, String expectedTitle) throws Exception {
        // Arrange
        Product mockProduct = Product.builder()
                .id(UUID.randomUUID())
                .name(expectedTitle)
                .price(BigDecimal.valueOf(100.0))
                .active(true)
                .build();
        
        org.springframework.data.domain.Page<Product> mockPage = new org.springframework.data.domain.PageImpl<>(
                List.of(mockProduct),
                org.springframework.data.domain.PageRequest.of(0, 20),
                1
        );

        when(productService.searchAndFilterProducts(eq(q), eq(catId), eq(mkt), any(), any()))
                .thenReturn(mockPage);

        // Act & Assert
        var request = get("/api/products");
        if (q != null) request.param("q", q);
        if (catId != null) request.param("categoryId", catId.toString());
        if (mkt != null) request.param("marketplace", mkt);

        mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title", is(expectedTitle)));
    }

    private static Stream<Arguments> provideSearchFilters() {
        UUID catId = UUID.randomUUID();
        return Stream.of(
            Arguments.of("CF-TermoSimples", "vela", null, null, "Vela Branca"),
            Arguments.of("CF-Categoria", null, catId, null, "Produto da Categoria"),
            Arguments.of("CF-Marketplace", null, null, "MERCADO_LIVRE", "Produto ML"),
            Arguments.of("CF-BuscaAcents", "exú", null, null, "Tridente de Exú"),
            Arguments.of("CF-Vazio", "", null, null, "Qualquer Produto")
        );
    }

    @DisplayName("DDT: Detalhes do Produto - Sucesso/Falha")
    @ParameterizedTest(name = "{0}: GET /api/products/{1}")
    @MethodSource("provideGetByIdScenarios")
    void getById_DDT(String scenario, UUID id, boolean exists, int expectedStatus) throws Exception {
        if (exists) {
            Product p = Product.builder().id(id).name("Found").build();
            when(productService.findById(id)).thenReturn(p);
        } else {
            when(productService.findById(id)).thenThrow(new com.atelie.ecommerce.domain.exception.NotFoundException("Not found"));
        }

        mockMvc.perform(get("/api/products/" + id))
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> provideGetByIdScenarios() {
        UUID validId = UUID.randomUUID();
        return Stream.of(
            Arguments.of("CF-Encontrado", validId, true, 200),
            Arguments.of("FE-NaoEncontrado", UUID.randomUUID(), false, 404)
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_ValidPayload_ShouldReturn( ) throws Exception {
        ProductCreateRequest request = createBaseCreateRequest("New Product");
        Product savedProduct = Product.builder().id(UUID.randomUUID()).name("New Product").price(BigDecimal.TEN).build();
        when(productService.saveProduct(any(), any())).thenReturn(savedProduct);

        MockMultipartFile productPart = new MockMultipartFile("product", "", MediaType.APPLICATION_JSON_VALUE, objectMapper.writeValueAsBytes(request));

        mockMvc.perform(multipart("/api/products").file(productPart))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("New Product")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteProduct_ShouldReturn204() throws Exception {
        mockMvc.perform(delete("/api/products/" + UUID.randomUUID()))
                .andExpect(status().isNoContent());
    }
}
