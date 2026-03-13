package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ProductControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private JpaCategoryRepository categoryRepository;

        @Autowired
        private JpaProductRepository productRepository;

        @Autowired
        private com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository variantRepository;

        @Autowired
        private com.atelie.ecommerce.domain.inventory.InventoryRepository inventoryRepository;

        private UUID categoryId;

        @BeforeEach
        void setup() {
                inventoryRepository.deleteAll();
                variantRepository.deleteAll();
                productRepository.deleteAll();
                categoryRepository.deleteAll();

                CategoryEntity category = new CategoryEntity();
                category.setName("Test Category");
                category.setId(UUID.randomUUID());
                category.setActive(true);
                categoryId = categoryRepository.save(category).getId();
        }

        private com.atelie.ecommerce.api.catalog.product.dto.CreateProductRequest createBaseRequest(String name) {
                com.atelie.ecommerce.api.catalog.product.dto.CreateProductRequest request = new com.atelie.ecommerce.api.catalog.product.dto.CreateProductRequest();
                request.setName(name);
                request.setDescription("Desc");
                request.setPrice(BigDecimal.valueOf(100.00));
                request.setCategoryId(categoryId);
                request.setActive(true);
                return request;
        }

        @Test
        @WithMockUser(username = "admin", roles = { "ADMIN" })
        void createProduct_ValidPayload_ShouldReturn200AndCreatedProduct() throws Exception {
                var request = createBaseRequest("Integration Product");

                org.springframework.mock.web.MockMultipartFile productPart = new org.springframework.mock.web.MockMultipartFile(
                                "product",
                                "",
                                "application/json",
                                objectMapper.writeValueAsString(request).getBytes());

                mockMvc.perform(multipart("/api/products")
                                .file(productPart)
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.id", notNullValue()))
                                .andExpect(jsonPath("$.title", is("Integration Product")));
        }

        @Test
        @WithMockUser(username = "admin", roles = { "ADMIN" })
        void createProduct_WithVariants_ShouldReturnStatusCreated() throws Exception {
                var request = createBaseRequest("Product with Variants");
                var variantRequest = new com.atelie.ecommerce.api.catalog.product.dto.CreateProductRequest.VariantRequest(
                                null, "SKU-VAR-1", null, null, BigDecimal.valueOf(150.00), null, 10,
                                null, null, null, null, "Red", null, null, null, false
                );
                request.setVariants(List.of(variantRequest));

                org.springframework.mock.web.MockMultipartFile productPart = new org.springframework.mock.web.MockMultipartFile(
                                "product",
                                "",
                                "application/json",
                                objectMapper.writeValueAsString(request).getBytes());

                mockMvc.perform(multipart("/api/products")
                                .file(productPart)
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                 .andExpect(status().isCreated())
                                 .andExpect(jsonPath("$.id", notNullValue()))
                                 .andExpect(jsonPath("$.variants", hasSize(1)))
                                 .andExpect(jsonPath("$.variants[0].sku", is("SKU-VAR-1")))
                                 .andExpect(jsonPath("$.variants[0].stock", is(10)));
        }

        @Test
        @WithMockUser(username = "admin", roles = { "ADMIN" })
        void updateProduct_ExistingProduct_ShouldUpdateAndReturn200() throws Exception {
                // Arrange
                ProductEntity existing = new ProductEntity();
                existing.setName("Old Name");
                existing.setPrice(BigDecimal.TEN);
                existing.setCategory(categoryRepository.findById(categoryId).get());
                ProductEntity saved = productRepository.save(existing);

                var updatePayload = createBaseRequest("Updated Name");
                updatePayload.setDescription("Updated Desc");
                updatePayload.setPrice(BigDecimal.valueOf(200.00));

                // Act & Assert
                org.springframework.mock.web.MockMultipartFile updatePart = new org.springframework.mock.web.MockMultipartFile(
                                "product",
                                "",
                                "application/json",
                                objectMapper.writeValueAsString(updatePayload).getBytes());

                mockMvc.perform(multipart("/api/products/" + saved.getId())
                                .file(updatePart)
                                .with(request -> {
                                        request.setMethod("PUT");
                                        return request;
                                })
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.title", is("Updated Name")))
                                .andExpect(jsonPath("$.price", is(200.0)));
        }

        @Test
        @WithMockUser(username = "admin", roles = { "ADMIN" })
        void updateProduct_WithVariants_ShouldUpdateVariants() throws Exception {
                // Arrange
                ProductEntity existing = new ProductEntity();
                existing.setName("Base Product");
                existing.setPrice(BigDecimal.TEN);
                existing.setCategory(categoryRepository.findById(categoryId).get());
                
                com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity initialVariant = new com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity();
                initialVariant.setSku("INITIAL-SKU");
                initialVariant.setPrice(BigDecimal.TEN);
                initialVariant.setStockQuantity(10);
                initialVariant.setProduct(existing);
                existing.getVariants().add(initialVariant);
                
                ProductEntity saved = productRepository.save(existing);

                var updatePayload = createBaseRequest("Base Product");
                var variantRequest = new com.atelie.ecommerce.api.catalog.product.dto.CreateProductRequest.VariantRequest(
                                saved.getVariants().iterator().next().getId(), "SKU-UPDATE-1", null, null, BigDecimal.valueOf(150.00), null, 20,
                                null, null, null, null, null, "XL", null, null, false
                );
                updatePayload.setVariants(List.of(variantRequest));

                // Act & Assert
                org.springframework.mock.web.MockMultipartFile updatePart = new org.springframework.mock.web.MockMultipartFile(
                                "product",
                                "",
                                "application/json",
                                objectMapper.writeValueAsString(updatePayload).getBytes());

                mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(org.springframework.http.HttpMethod.PUT, "/api/products/" + saved.getId())
                                .file(updatePart)
                                .contentType(org.springframework.http.MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.variants", hasSize(1)))
                                .andExpect(jsonPath("$.variants[0].sku", is("SKU-UPDATE-1")))
                                 .andExpect(jsonPath("$.variants[0].stock", is(20)));
        }

        @Test
        @WithMockUser(username = "admin", roles = { "ADMIN" })
        void updateProduct_NonExistent_ShouldReturn404() throws Exception {
                var updatePayload = createBaseRequest("Ghost");

                org.springframework.mock.web.MockMultipartFile updateGhostPart = new org.springframework.mock.web.MockMultipartFile(
                                "product",
                                "",
                                "application/json",
                                objectMapper.writeValueAsString(updatePayload).getBytes());

                mockMvc.perform(multipart("/api/products/" + UUID.randomUUID())
                                .file(updateGhostPart)
                                .with(request -> {
                                        request.setMethod("PUT");
                                        return request;
                                })
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isNotFound());
        }

	@Test
	@WithMockUser(username = "admin", roles = { "ADMIN" })
	void deleteProduct_SoftDelete_ShouldMarkAsDeleted() throws Exception {
		// Arrange
		ProductEntity product = new ProductEntity();
		product.setName("Product to Delete");
		product.setPrice(BigDecimal.TEN);
		product.setCategory(categoryRepository.findById(categoryId).get());
		product.setActive(true);
		product.setDeleted(false);
		ProductEntity saved = productRepository.save(product);

		// Act - Delete
		mockMvc.perform(delete("/api/products/" + saved.getId()))
				.andExpect(status().isNoContent());

		// Assert - Should NOT find via standard ID search
		mockMvc.perform(get("/api/products/" + saved.getId()))
				.andExpect(status().isNotFound());

		// Assert - Should NOT find in list
		mockMvc.perform(get("/api/products"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)));

		// Verify in DB directly
		ProductEntity inDb = productRepository.findById(saved.getId()).orElseThrow();
		assert inDb.getDeleted();
		assert !inDb.getActive();
	}
}
