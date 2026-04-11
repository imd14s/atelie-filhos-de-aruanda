package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.domain.catalog.model.ProductImageResponse;
import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JpaProductRepository productRepository;

    @Autowired
    private JpaCategoryRepository categoryRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    private CategoryEntity category;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();

        category = new CategoryEntity();
        category.setId(UUID.randomUUID());
        category.setName("Integration Test Category");
        category.setActive(true);
        categoryRepository.save(category);
    }

    private ProductCreateRequest createBaseRequest(String name) {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName(name);
        request.setDescription("Product Description");
        request.setPrice(new BigDecimal("99.90"));
        request.setOriginalPrice(new BigDecimal("120.00"));
        request.setWeight(new BigDecimal("0.5"));
        request.setHeight(new BigDecimal("10"));
        request.setWidth(new BigDecimal("15"));
        request.setLength(new BigDecimal("20"));
        request.setCategoryId(category.getId());
        request.setActive(true);

        ProductCreateRequest.VariantRequest variant = new ProductCreateRequest.VariantRequest();
        variant.setName(name + " - Main");
        variant.setDescription("Variant Description");
        variant.setPrice(new BigDecimal("99.90"));
        variant.setStock(10);
        variant.setWeight(new BigDecimal("0.5"));
        variant.setHeight(new BigDecimal("10"));
        variant.setWidth(new BigDecimal("15"));
        variant.setLength(new BigDecimal("20"));
        variant.setIsMain(true);

        request.setVariants(List.of(variant));
        return request;
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_WithValidData_ShouldSucceed() throws Exception {
        var request = createBaseRequest("Test Product");
        UUID productId = UUID.randomUUID();
        
        com.atelie.ecommerce.domain.catalog.model.Product mockDomain = com.atelie.ecommerce.domain.catalog.model.Product.builder()
                .id(productId)
                .name("Test Product")
                .build();
        
        given(productService.saveProduct(any(), any())).willReturn(mockDomain);

        org.springframework.mock.web.MockMultipartFile productPart = new org.springframework.mock.web.MockMultipartFile(
                "product",
                "",
                "application/json",
                objectMapper.writeValueAsString(request).getBytes());

        mockMvc.perform(multipart("/api/products")
                .file(productPart)
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(productId.toString()))
                .andExpect(jsonPath("$.title").value("Test Product"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void uploadImage_ShouldSucceed() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-image.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                "fake image content".getBytes());

        UUID randomId = UUID.randomUUID();
        ProductImageResponse mockResponse = new ProductImageResponse(randomId, "http://res.cloudinary.com/test.jpg");

        given(productService.uploadImage(any())).willReturn(mockResponse);

        mockMvc.perform(multipart("/api/products/images")
                .file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(randomId.toString()))
                .andExpect(jsonPath("$.url").value("http://res.cloudinary.com/test.jpg"));
    }



    @Test
    void searchProducts_ByCategory_ShouldReturnList() throws Exception {
        UUID productId = UUID.randomUUID();
        com.atelie.ecommerce.domain.catalog.model.Product domain = com.atelie.ecommerce.domain.catalog.model.Product.builder()
                .id(productId)
                .name("Category Product")
                .description("Description")
                .price(BigDecimal.TEN)
                .stockQuantity(10)
                .active(true)
                .alertEnabled(true)
                .categoryId(category.getId())
                .media(new java.util.ArrayList<>())
                .variants(new java.util.ArrayList<>())
                .build();
        
        org.springframework.data.domain.Pageable pageableRequest = org.springframework.data.domain.PageRequest.of(0, 10);
        org.springframework.data.domain.Page<com.atelie.ecommerce.domain.catalog.model.Product> page = 
                new org.springframework.data.domain.PageImpl<>(List.of(domain), pageableRequest, 1);

        given(productService.searchAndFilterProducts(any(), any(), any(), any(), any())).willReturn(page);

        mockMvc.perform(get("/api/products")
                .param("categoryId", category.getId().toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title").value("Category Product"));
    }
    @Test
    @WithMockUser(roles = "ADMIN")
    void patchProduct_ShouldSucceed() throws Exception {
        UUID productId = UUID.randomUUID();
        
        com.atelie.ecommerce.domain.catalog.model.Product mockDomain = com.atelie.ecommerce.domain.catalog.model.Product.builder()
                .id(productId)
                .name("Patched Name")
                .description("Original Description")
                .build();
        
        given(productService.patchProduct(any(), any())).willReturn(mockDomain);

        java.util.Map<String, Object> updates = new java.util.HashMap<>();
        updates.put("name", "Patched Name");

        mockMvc.perform(patch("/api/products/{id}", productId)
                .content(objectMapper.writeValueAsString(updates))
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Patched Name"));
    }
}
