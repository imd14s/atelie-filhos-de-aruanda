package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.exception.InvalidEntityException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DDT Test para o ProductController com foco em Security Hardening (RBAC e Intercepção de Erros).
 * O objetivo é garantir que as camadas de segurança (Spring Security e Exception Handling) 
 * funcionem conforme o plano de blindagem.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ProductControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @DisplayName("Cenários de Controle de Acesso e Hardening de Payload")
    @ParameterizedTest(name = "{0}")
    @MethodSource("provideSecurityScenarios")
    void securityAndHardeningTest(String scenario, String userRole, ProductCreateRequest request, int expectedStatus, boolean mockError) throws Exception {
        
        // Setup mock if needed
        if (mockError) {
            when(productService.saveProduct(any(), any())).thenThrow(new InvalidEntityException("Security Violation: SQL Injection detected"));
        } else {
            when(productService.saveProduct(any(), any())).thenReturn(Product.builder()
                    .id(UUID.randomUUID())
                    .name(request != null ? request.getName() : "Safe Product")
                    .build());
        }

        MockMultipartFile productPart = null;
        if (request != null) {
            productPart = new MockMultipartFile(
                    "product",
                    "",
                    MediaType.APPLICATION_JSON_VALUE,
                    objectMapper.writeValueAsString(request).getBytes()
            );
        }

        var requestBuilder = MockMvcRequestBuilders.multipart("/api/products");
        if (productPart != null) {
            requestBuilder.file(productPart);
        }

        // Apply authentication manually if specified in scenario
        if (userRole != null) {
            requestBuilder.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("testUser").roles(userRole));
        }

        mockMvc.perform(requestBuilder)
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> provideSecurityScenarios() {
        return Stream.of(
            // --- RBAC Scenarios ---
            Arguments.of("C01: [RBAC] Admin deve criar produto", "ADMIN", createValidRequest("Admin Product"), 201, false),
            Arguments.of("C02: [RBAC] Employee deve criar produto", "EMPLOYEE", createValidRequest("Staff Product"), 201, false),
            Arguments.of("C03: [RBAC] Customer deve ser bloqueado", "CUSTOMER", createValidRequest("Hacker Product"), 403, false),
            Arguments.of("C04: [RBAC] Anonimo deve ser bloqueado", null, createValidRequest("Anon Product"), 401, false),

            // --- Hardening Scenarios ---
            Arguments.of("C05: [Intercepção] Service detecta ataque -> Controller retorna 422", "ADMIN", createValidRequest("SQL Injector"), 422, true),
            
            // --- Validation Scenarios (Spring @Valid) ---
            Arguments.of("C06: [Validação] Payload inválido (peso negativo) -> 422", "ADMIN", createInvalidRequest("Invalid Product"), 422, false)
        );
    }

    private static ProductCreateRequest createValidRequest(String name) {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName(name);
        request.setDescription("Clean Description");
        request.setPrice(BigDecimal.TEN);
        request.setWeight(new BigDecimal("1.0"));
        request.setHeight(new BigDecimal("1.0"));
        request.setWidth(new BigDecimal("1.0"));
        request.setLength(new BigDecimal("1.0"));
        request.setCategoryId(UUID.randomUUID());
        request.setActive(true);
        
        ProductCreateRequest.VariantRequest variant = new ProductCreateRequest.VariantRequest();
        variant.setName(name + " v1");
        variant.setPrice(BigDecimal.TEN);
        variant.setStock(10);
        variant.setIsMain(true);
        variant.setWeight(new BigDecimal("1.0"));
        variant.setHeight(new BigDecimal("1.0"));
        variant.setWidth(new BigDecimal("1.0"));
        variant.setLength(new BigDecimal("1.0"));
        
        request.setVariants(List.of(variant));
        return request;
    }

    private static ProductCreateRequest createInvalidRequest(String name) {
        ProductCreateRequest request = createValidRequest(name);
        request.setWeight(new BigDecimal("-1.0")); // Invalid
        return request;
    }
}
