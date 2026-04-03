package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.api.catalog.product.dto.ProductCreateRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductUpdateRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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
                .categoryId(categoryId)
                .active(true)
                .variants(List.of(
                        ProductCreateRequest.VariantRequest.builder()
                                .name(title)
                                .description(title + " Description")
                                .sku("SKU-" + UUID.randomUUID().toString().substring(0, 8))
                                .price(BigDecimal.valueOf(100.0))
                                .stock(10)
                                .isMain(true)
                                .build()
                ))
                .build();
    }

    private ProductUpdateRequest createBaseUpdateRequest(String title) {
        return ProductUpdateRequest.builder()
                .categoryId(categoryId)
                .active(true)
                .variants(List.of(
                        ProductUpdateRequest.VariantRequest.builder()
                                .name(title)
                                .description(title + " Description")
                                .sku("SKU-" + title)
                                .price(BigDecimal.valueOf(100.0))
                                .stock(10)
                                .isMain(true)
                                .build()
                ))
                .build();
    }

    @Test
    void createProduct_ValidPayload_ShouldReturn201AndCreatedProduct() throws Exception {
        ProductCreateRequest request = createBaseCreateRequest("New Product");
        
        Product savedProduct = Product.builder()
                .id(UUID.randomUUID())
                .name("New Product")
                .price(BigDecimal.valueOf(100.0))
                .active(true)
                .build();

        when(productService.saveProduct(any(Product.class), any())).thenReturn(savedProduct);

        MockMultipartFile productPart = new MockMultipartFile(
                "product",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        mockMvc.perform(multipart("/api/products")
                        .file(productPart))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.title", is("New Product")))
                .andExpect(jsonPath("$.price", is(100.0)));
    }

    @Test
    void updateProduct_ExistingProduct_ShouldUpdateAndReturn200() throws Exception {
        UUID productId = UUID.randomUUID();
        ProductUpdateRequest request = createBaseUpdateRequest("Updated Product");
        
        Product updatedProduct = Product.builder()
                .id(productId)
                .name("Updated Product")
                .price(BigDecimal.valueOf(100.0))
                .active(true)
                .build();

        when(productService.updateProduct(eq(productId), any(Product.class), any())).thenReturn(updatedProduct);

        MockMultipartFile productPart = new MockMultipartFile(
                "product",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        mockMvc.perform(multipart("/api/products/" + productId)
                        .file(productPart)
                        .with(builder -> {
                            builder.setMethod("PUT");
                            return builder;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Updated Product")))
                .andExpect(jsonPath("$.price", is(100.0)));
    }

    @Test
    void updateProduct_WithVariants_ShouldUpdateVariants() throws Exception {
        UUID productId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        
        ProductUpdateRequest request = ProductUpdateRequest.builder()
                .categoryId(categoryId)
                .active(true)
                .variants(List.of(
                        ProductUpdateRequest.VariantRequest.builder()
                                .id(variantId)
                                .name("Product with Variants")
                                .sku("VAR-1")
                                .price(BigDecimal.valueOf(120.0))
                                .stock(15)
                                .isMain(true)
                                .build()
                ))
                .build();

        Product updatedProduct = Product.builder()
                .id(productId)
                .name("Product with Variants")
                .price(BigDecimal.valueOf(120.0))
                .variants(List.of(
                        com.atelie.ecommerce.domain.catalog.model.ProductVariant.builder()
                                .id(variantId)
                                .sku("VAR-1")
                                .price(BigDecimal.valueOf(120.0))
                                .stockQuantity(15)
                                .isMain(true)
                                .build()
                ))
                .build();

        when(productService.updateProduct(eq(productId), any(Product.class), any())).thenReturn(updatedProduct);

        MockMultipartFile productPart = new MockMultipartFile(
                "product",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        mockMvc.perform(multipart("/api/products/" + productId)
                        .file(productPart)
                        .with(builder -> {
                            builder.setMethod("PUT");
                            return builder;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variants", hasSize(1)))
                .andExpect(jsonPath("$.variants[0].sku", is("VAR-1")))
                .andExpect(jsonPath("$.variants[0].stock", is(15)));
    }

    @Test
    void updateProduct_NonExistent_ShouldReturn404() throws Exception {
        UUID productId = UUID.randomUUID();
        ProductUpdateRequest request = createBaseUpdateRequest("Non-existent");

        when(productService.updateProduct(eq(productId), any(Product.class), any()))
                .thenThrow(new com.atelie.ecommerce.api.common.exception.NotFoundException("Produto não encontrado"));

        MockMultipartFile productPart = new MockMultipartFile(
                "product",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        mockMvc.perform(multipart("/api/products/" + productId)
                        .file(productPart)
                        .with(builder -> {
                            builder.setMethod("PUT");
                            return builder;
                        }))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteProduct_ShouldReturn204() throws Exception {
        UUID productId = UUID.randomUUID();
        
        mockMvc.perform(delete("/api/products/" + productId))
                .andExpect(status().isNoContent());
    }

    @Test
    void getAllProducts_WithFilters_ShouldReturn200() throws Exception {
        Product mockProduct = Product.builder()
                .id(UUID.randomUUID())
                .name("Mocked Product")
                .price(BigDecimal.valueOf(100.0))
                .active(true)
                .build();
        
        org.springframework.data.domain.Page<Product> mockPage = new org.springframework.data.domain.PageImpl<>(
                List.of(mockProduct),
                org.springframework.data.domain.PageRequest.of(0, 20),
                1
        );

        when(productService.searchAndFilterProducts(eq("vela"), eq(categoryId), eq("LOJA_VIRTUAL"), eq("low"), any()))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/products")
                        .param("q", "vela")
                        .param("categoryId", categoryId.toString())
                        .param("marketplace", "LOJA_VIRTUAL")
                        .param("stockFilter", "low")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title", is("Mocked Product")));
    }

    @Test
    void getAllProducts_WithAccentQuery_ShouldReturn200() throws Exception {
        Product mockProduct = Product.builder()
                .id(UUID.randomUUID())
                .name("Tridente de Exú")
                .active(true)
                .build();
        
        org.springframework.data.domain.Page<Product> mockPage = new org.springframework.data.domain.PageImpl<>(
                List.of(mockProduct),
                org.springframework.data.domain.PageRequest.of(0, 20),
                1
        );

        when(productService.searchAndFilterProducts(eq("exu"), isNull(), isNull(), isNull(), any()))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/products")
                        .param("q", "exu")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title", is("Tridente de Exú")));
    }

    @Test
    void getAllProducts_EmptyQuery_ShouldReturn200() throws Exception {
        Product mockProduct = Product.builder()
                .id(UUID.randomUUID())
                .name("Qualquer Produto")
                .active(true)
                .build();
        
        org.springframework.data.domain.Page<Product> mockPage = new org.springframework.data.domain.PageImpl<>(
                List.of(mockProduct),
                org.springframework.data.domain.PageRequest.of(0, 20),
                1
        );

        when(productService.searchAndFilterProducts(eq(""), isNull(), isNull(), isNull(), any()))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/products")
                        .param("q", "")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title", is("Qualquer Produto")));
    }
}
