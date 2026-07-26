package com.atelie.ecommerce.api.dashboard;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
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
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.TestConstants;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] ProductManagementController - Integration Tests")
class ProductManagementControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private ProductService productService;

	@MockBean
	private ProductResponseMapper productResponseMapper;

	private Product testProduct;

	@BeforeEach
	void setUp() {
		testProduct = Product.builder().id(TestConstants.productUuid())
				.active(true)
				.alertEnabled(false)
				.variants(List.of(
					com.atelie.ecommerce.domain.catalog.model.ProductVariant.builder()
						.title("Test Product")
						.description("Test Description")
						.price(BigDecimal.valueOf(99.90))
						.stock(10)
						.isMain(true)
						.build()
				))
				.build();
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF] List all products should return paged results")
	void listAll_ValidRequest_ShouldReturnProducts() throws Exception {
		ProductResponse response = ProductResponse.builder().productId(testProduct.getId())
				.variants(List.of(
					com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse.builder()
						.title("Test Product")
						.price(BigDecimal.valueOf(99.90))
						.build()
				))
				.title("Test Product")
				.build();

		Page<Product> page = new PageImpl<>(List.of(testProduct), PageRequest.of(0, 10), 1);

		when(productService.searchAndFilterProducts(any(), any(), any(), eq(false), any(Pageable.class))).thenReturn(page);
		lenient().when(productResponseMapper.toResponse(any())).thenReturn(response);
		lenient().when(productResponseMapper.toResponse(eq(testProduct))).thenReturn(response);

		mockMvc.perform(get("/api/dashboard/products").param("page", "0").param("size", "10")).andDo(print())
				.andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray())
				.andExpect(jsonPath("$.content").isNotEmpty())
				.andExpect(jsonPath("$.content[0].title").value("Test Product"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[CF] Toggle alert should return updated product")
	void toggleAlert_ValidProduct_ShouldSucceed() throws Exception {
		Product toggledProduct = Product.builder().id(testProduct.getId())
				.active(testProduct.getActive()).alertEnabled(true)
				.variants(testProduct.getVariants())
				.build();

		ProductResponse response = ProductResponse.builder().productId(toggledProduct.getId())
				.variants(List.of(
					com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse.builder()
						.title("Test Product")
						.price(BigDecimal.valueOf(99.90))
						.build()
				))
				.title("Test Product")
				.build();

		when(productService.toggleAlert(testProduct.getId())).thenReturn(toggledProduct);
		when(productResponseMapper.toResponse(toggledProduct)).thenReturn(response);

		mockMvc.perform(patch("/api/dashboard/products/{id}/alert", testProduct.getId())).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(testProduct.getId().toString()));
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	@DisplayName("[SA] Customer cannot access dashboard products")
	void listAll_CustomerRole_ShouldFail() throws Exception {
		mockMvc.perform(get("/api/dashboard/products")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	@DisplayName("[SA] Customer cannot toggle alert")
	void toggleAlert_CustomerRole_ShouldFail() throws Exception {
		mockMvc.perform(patch("/api/dashboard/products/{id}/alert", UUID.randomUUID()))
				.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("[SA] Unauthenticated user cannot access dashboard products")
	void listAll_Unauthenticated_ShouldFail() throws Exception {
		mockMvc.perform(get("/api/dashboard/products")).andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	@DisplayName("[BC] List with pagination should work correctly")
	void listAll_Pagination_ShouldWork() throws Exception {
		ProductResponse response = ProductResponse.builder().productId(testProduct.getId()).title(testProduct.getTitle())
				.price(testProduct.getPrice()).build();

		Page<Product> page = new PageImpl<>(List.of(testProduct), PageRequest.of(1, 5), 20);

		when(productService.searchAndFilterProducts(any(), any(), any(), eq(false), any(Pageable.class))).thenReturn(page);
		when(productResponseMapper.toResponse(any())).thenReturn(response);

		mockMvc.perform(get("/api/dashboard/products").param("page", "1").param("size", "5")).andExpect(status().isOk())
				.andExpect(jsonPath("$.number").value(1)).andExpect(jsonPath("$.size").value(5));
	}
}
