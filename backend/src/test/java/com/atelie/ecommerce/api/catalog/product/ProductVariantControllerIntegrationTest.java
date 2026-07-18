package com.atelie.ecommerce.api.catalog.product;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.TestConstants;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.dto.catalog.product.CreateVariantRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse;
import com.atelie.ecommerce.application.dto.catalog.product.UpdateVariantRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] ProductVariantController - Integration Tests")
class ProductVariantControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private ProductVariantService productVariantService;

	@MockBean
	private ProductResponseMapper productResponseMapper;

	private UUID productId;
	private CreateVariantRequest validRequest;

	@BeforeEach
	void setUp() {
		productId = TestConstants.productUuid();
		validRequest = new CreateVariantRequest("SKU-TEST-001", "2123456789012", BigDecimal.valueOf(99.90), null, 10, "Azul",
				"M", null, null, null, null, null, null, null);
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF] Create variant should succeed")
	void create_ValidRequest_ShouldSucceed() throws Exception {
		ProductVariant mockVariant = ProductVariant.builder().variantId(UUID.randomUUID()).sku("SKU-TEST-001")
				.gtin("2123456789012").price(BigDecimal.valueOf(99.90)).stock(10).color("Azul").size("M").build();

		ProductVariantResponse mockResponse = ProductVariantResponse.builder().variantId(mockVariant.getId())
				.sku(mockVariant.getSku()).gtin(mockVariant.getGtin()).price(mockVariant.getPrice())
				.color(mockVariant.getColor()).size(mockVariant.getSize()).build();

		when(productVariantService.create(eq(productId), any())).thenReturn(mockVariant);
		when(productResponseMapper.toVariantResponse(mockVariant)).thenReturn(mockResponse);

		mockMvc.perform(post("/api/products/{productId}/variants", productId).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(validRequest))).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(mockVariant.getId().toString()))
				.andExpect(jsonPath("$.sku").value("SKU-TEST-001"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[FE] Create variant with null price should fail validation")
	void create_NullPrice_ShouldFail() throws Exception {
		CreateVariantRequest requestWithNullPrice = new CreateVariantRequest("SKU-TEST-002", null, null, null, 5, "Vermelho",
				"G", null, null, null, null, null, null, null);

		mockMvc.perform(post("/api/products/{productId}/variants", productId).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(requestWithNullPrice)))
				.andExpect(status().isUnprocessableEntity());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[FE] Create variant with negative price should fail")
	void create_NegativePrice_ShouldFail() throws Exception {
		CreateVariantRequest requestWithNegativePrice = new CreateVariantRequest("SKU-TEST-003", null,
				BigDecimal.valueOf(-10), null, 5, "Verde", "P", null, null, null, null, null, null, null);

		mockMvc.perform(post("/api/products/{productId}/variants", productId).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(requestWithNegativePrice)))
				.andExpect(status().isUnprocessableEntity());
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	@DisplayName("[SA] Customer cannot create variants")
	void create_CustomerRole_ShouldFail() throws Exception {
		mockMvc.perform(post("/api/products/{productId}/variants", productId).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(validRequest))).andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("[SA] Unauthenticated user cannot create variants")
	void create_Unauthenticated_ShouldFail() throws Exception {
		mockMvc.perform(post("/api/products/{productId}/variants", productId).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(validRequest))).andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF] List variants should return paged results")
	void list_ValidProduct_ShouldReturnVariants() throws Exception {
		ProductVariant variant = ProductVariant.builder().variantId(UUID.randomUUID()).sku("SKU-TEST-001")
				.price(BigDecimal.valueOf(99.90)).build();

		ProductVariantResponse response = ProductVariantResponse.builder().variantId(variant.getId())
				.sku(variant.getSku()).price(variant.getPrice()).build();

		Page<ProductVariant> page = new PageImpl<>(List.of(variant), PageRequest.of(0, 10), 1);

		when(productVariantService.listByProduct(eq(productId), any(PageRequest.class))).thenReturn(page);
		when(productResponseMapper.toVariantResponse(variant)).thenReturn(response);

		mockMvc.perform(get("/api/products/{productId}/variants", productId).param("page", "0").param("size", "10"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray())
				.andExpect(jsonPath("$.content").isNotEmpty())
				.andExpect(jsonPath("$.content[0].sku").value("SKU-TEST-001"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[BC] List variants with invalid page should use default")
	void list_InvalidPage_ShouldUseDefault() throws Exception {
		ProductVariant variant = ProductVariant.builder().variantId(UUID.randomUUID()).sku("SKU-TEST-001")
				.price(BigDecimal.valueOf(99.90)).build();

		ProductVariantResponse response = ProductVariantResponse.builder().variantId(variant.getId())
				.sku(variant.getSku()).price(variant.getPrice()).build();

		Page<ProductVariant> page = new PageImpl<>(List.of(variant), PageRequest.of(0, 20), 1);

		when(productVariantService.listByProduct(eq(productId), any(PageRequest.class))).thenReturn(page);
		when(productResponseMapper.toVariantResponse(variant)).thenReturn(response);

  mockMvc.perform(get("/api/products/{productId}/variants", productId).param("page", "-1").param("size", "1000"))
  .andExpect(status().isOk());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("[CF] PATCH with valid payload as ADMIN should return 200")
  void patch_ValidRequest_AsAdmin_ShouldReturn200() throws Exception {
    UUID variantId = TestConstants.variantUuid();
    UpdateVariantRequest updateRequest = new UpdateVariantRequest(
        "Updated Title", null, null, null, null, BigDecimal.valueOf(149.99), null, null, null, null, null, null, null, null, null, null);

    ProductVariant mockVariant = ProductVariant.builder()
        .variantId(variantId).productId(productId).sku("SKU-TEST-001")
        .title("Updated Title").price(BigDecimal.valueOf(149.99)).build();

    ProductVariantResponse mockResponse = ProductVariantResponse.builder()
        .variantId(variantId).sku("SKU-TEST-001")
        .title("Updated Title").price(BigDecimal.valueOf(149.99)).build();

    when(productVariantService.update(eq(productId), eq(variantId), any(UpdateVariantRequest.class)))
        .thenReturn(mockVariant);
    when(productResponseMapper.toVariantResponse(mockVariant)).thenReturn(mockResponse);

    mockMvc.perform(patch("/api/products/{productId}/variants/{variantId}", productId, variantId)
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title").value("Updated Title"));
  }

  @Test
  @DisplayName("[SA] PATCH without auth should return 401")
  void patch_Unauthenticated_ShouldReturn401() throws Exception {
    UUID variantId = TestConstants.variantUuid();
    UpdateVariantRequest updateRequest = new UpdateVariantRequest(
        "Title", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);

    mockMvc.perform(patch("/api/products/{productId}/variants/{variantId}", productId, variantId)
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "CUSTOMER")
  @DisplayName("[SA] PATCH as CUSTOMER should return 403")
  void patch_AsCustomer_ShouldReturn403() throws Exception {
    UUID variantId = TestConstants.variantUuid();
    UpdateVariantRequest updateRequest = new UpdateVariantRequest(
        "Title", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);

    mockMvc.perform(patch("/api/products/{productId}/variants/{variantId}", productId, variantId)
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("[FE] PATCH with non-existent product should return 404")
  void patch_NonExistentProduct_ShouldReturn404() throws Exception {
    UUID variantId = TestConstants.variantUuid();
    UUID unknownProduct = UUID.randomUUID();
    UpdateVariantRequest updateRequest = new UpdateVariantRequest(
        "Title", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);

    when(productVariantService.update(eq(unknownProduct), eq(variantId), any(UpdateVariantRequest.class)))
        .thenThrow(new NotFoundException("Product not found"));

    mockMvc.perform(patch("/api/products/{productId}/variants/{variantId}", unknownProduct, variantId)
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isNotFound());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("[FE] PATCH with invalid payload should return 422")
  void patch_InvalidPayload_ShouldReturn422() throws Exception {
    UUID variantId = TestConstants.variantUuid();
    String invalidJson = "{\"price\": -50.00, \"stock\": -10}";

    mockMvc.perform(patch("/api/products/{productId}/variants/{variantId}", productId, variantId)
        .contentType(MediaType.APPLICATION_JSON)
        .content(invalidJson))
        .andExpect(status().isUnprocessableEntity());
  }

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF] DELETE existing variant as ADMIN returns 204")
	void delete_ExistingVariant_AsAdmin_ShouldReturn204() throws Exception {
		UUID variantId = UUID.randomUUID();
		doNothing().when(productVariantService).delete(productId, variantId);

		mockMvc.perform(delete("/api/products/{productId}/variants/{variantId}", productId, variantId))
				.andExpect(status().isNoContent());
	}

	@Test
	@DisplayName("[SA] DELETE without auth returns 401")
	void delete_Unauthenticated_ShouldReturn401() throws Exception {
		UUID variantId = UUID.randomUUID();

		mockMvc.perform(delete("/api/products/{productId}/variants/{variantId}", productId, variantId))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	@DisplayName("[SA] DELETE as CUSTOMER returns 403")
	void delete_AsCustomer_ShouldReturn403() throws Exception {
		UUID variantId = UUID.randomUUID();

		mockMvc.perform(delete("/api/products/{productId}/variants/{variantId}", productId, variantId))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[FE] DELETE non-existent variant returns 404")
	void delete_NonExistentVariant_ShouldReturn404() throws Exception {
		UUID variantId = UUID.randomUUID();
		doThrow(new NotFoundException("Variante não encontrada"))
				.when(productVariantService).delete(productId, variantId);

		mockMvc.perform(delete("/api/products/{productId}/variants/{variantId}", productId, variantId))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[FE] DELETE only variant returns 409")
	void delete_OnlyVariant_ShouldReturn409() throws Exception {
		UUID variantId = UUID.randomUUID();
		doThrow(new ConflictException("Produto deve ter ao menos 1 variante"))
				.when(productVariantService).delete(productId, variantId);

		mockMvc.perform(delete("/api/products/{productId}/variants/{variantId}", productId, variantId))
				.andExpect(status().isConflict());
	}
}
