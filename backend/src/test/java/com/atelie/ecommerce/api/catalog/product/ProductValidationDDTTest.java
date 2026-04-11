package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("[DDT] Product Validation - Mandatory Fields and Value Constraints")
public class ProductValidationDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JpaCategoryRepository categoryRepository;

    @MockBean
    private ProductService productService;

    private UUID categoryId;

    @BeforeEach
    void setUp() {
        categoryRepository.deleteAll();
        CategoryEntity category = new CategoryEntity();
        category.setId(UUID.randomUUID());
        category.setName("Validation Category");
        category.setActive(true);
        categoryRepository.save(category);
        this.categoryId = category.getId();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideInvalidProductRequests")
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Create Product - Should Fail Validation for Missing or Invalid Fields")
    void createProduct_InvalidData_ShouldReturn422(String scenario, ProductCreateRequest request) throws Exception {
        org.springframework.mock.web.MockMultipartFile productPart = new org.springframework.mock.web.MockMultipartFile(
                "product",
                "",
                "application/json",
                objectMapper.writeValueAsString(request).getBytes());

        mockMvc.perform(multipart("/api/products")
                .file(productPart)
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isUnprocessableEntity());
    }

    private static Stream<Arguments> provideInvalidProductRequests() {
        UUID validCategory = UUID.randomUUID(); // Doesn't matter for DTO validation test here as only syntax/constraints are checked

        return Stream.of(
            // 1. Mandatory Fields Missing
            Arguments.of("Missing Name", createRequest().withName(null).build()),
            Arguments.of("Empty Name", createRequest().withName("").build()),
            Arguments.of("Missing Category", createRequest().withCategoryId(null).build()),
            Arguments.of("Missing Price", createRequest().withPrice(null).build()),
            Arguments.of("Missing Weight", createRequest().withWeight(null).build()),
            Arguments.of("Missing Height", createRequest().withHeight(null).build()),
            Arguments.of("Missing Width", createRequest().withWidth(null).build()),
            Arguments.of("Missing Length", createRequest().withLength(null).build()),

            // 2. Negative Values
            Arguments.of("Negative Price", createRequest().withPrice(new BigDecimal("-10.0")).build()),
            Arguments.of("Negative Original Price", createRequest().withOriginalPrice(new BigDecimal("-5.0")).build()),
            Arguments.of("Negative Weight", createRequest().withWeight(new BigDecimal("-0.1")).build()),
            Arguments.of("Negative Height", createRequest().withHeight(new BigDecimal("-1.0")).build()),
            Arguments.of("Negative Width", createRequest().withWidth(new BigDecimal("-1.0")).build()),
            Arguments.of("Negative Length", createRequest().withLength(new BigDecimal("-1.0")).build())
        );
    }

    private static RequestBuilder createRequest() {
        return new RequestBuilder();
    }

    private static class RequestBuilder {
        private String name = "Valid Product";
        private UUID categoryId = UUID.randomUUID();
        private BigDecimal price = BigDecimal.TEN;
        private BigDecimal originalPrice = BigDecimal.valueOf(15.0);
        private BigDecimal weight = BigDecimal.ONE;
        private BigDecimal height = BigDecimal.ONE;
        private BigDecimal width = BigDecimal.ONE;
        private BigDecimal length = BigDecimal.ONE;

        public RequestBuilder withName(String name) { this.name = name; return this; }
        public RequestBuilder withCategoryId(UUID id) { this.categoryId = id; return this; }
        public RequestBuilder withPrice(BigDecimal price) { this.price = price; return this; }
        public RequestBuilder withOriginalPrice(BigDecimal op) { this.originalPrice = op; return this; }
        public RequestBuilder withWeight(BigDecimal w) { this.weight = w; return this; }
        public RequestBuilder withHeight(BigDecimal h) { this.height = h; return this; }
        public RequestBuilder withWidth(BigDecimal w) { this.width = w; return this; }
        public RequestBuilder withLength(BigDecimal l) { this.length = l; return this; }

        public ProductCreateRequest build() {
            ProductCreateRequest req = new ProductCreateRequest();
            req.setName(name);
            req.setCategoryId(categoryId);
            req.setPrice(price);
            req.setOriginalPrice(originalPrice);
            req.setWeight(weight);
            req.setHeight(height);
            req.setWidth(width);
            req.setLength(length);
            req.setActive(true);
            
            ProductCreateRequest.VariantRequest variant = new ProductCreateRequest.VariantRequest();
            variant.setName(name + " Variant");
            variant.setPrice(price);
            variant.setStock(10);
            variant.setIsMain(true);
            variant.setWeight(weight);
            variant.setHeight(height);
            variant.setWidth(width);
            variant.setLength(length);
            
            req.setVariants(List.of(variant));
            return req;
        }

        // Arguments.of requires the request object
        @Override
        public String toString() {
            return "DTO Request Mock";
        }
    }

    // Helper to allow method chaining inside Stream.of
    private static ProductCreateRequest withName(ProductCreateRequest r, String n) { r.setName(n); return r; }
    // Actually the static class above is better. I'll use it.
}
