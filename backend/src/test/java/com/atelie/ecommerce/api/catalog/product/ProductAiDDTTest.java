package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.security.test.context.support.WithMockUser;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DDT: Testes Orientados a Dados para funcionalidades de IA de Produtos.
 * Cobre a Fase 5 e valida a resiliência dos novos endpoints RESTful.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
public class ProductAiDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AiContentService aiService;

    @MockBean
    private ProductService productService;

    private record AiScenario(
            String description,
            UUID productId,
            String productName,
            String imageUrl,
            int expectedStatus,
            String expectedType // "description" ou "background"
    ) {}

    private static Stream<Arguments> aiScenarios() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        UUID id3 = UUID.randomUUID();
        
        return Stream.of(
            // Descrição
            Arguments.of(new AiScenario("Sucesso: Gerar descrição", id1, "Vela de Axé", "image.jpg", 200, "description")),
            
            // Remoção de Fundo
            Arguments.of(new AiScenario("Sucesso: Remover fundo", id2, "Estátua", "statue.jpg", 200, "background")),
            Arguments.of(new AiScenario("Erro: Remover fundo sem imagem", id3, "Sem Foto", null, 422, "background"))
        );
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("aiScenarios")
    void productAi_DDT(AiScenario scenario) throws Exception {
        // Setup Mocks
        Product product = Product.builder()
                .id(scenario.productId())
                .name(scenario.productName())
                .imageUrl(scenario.imageUrl())
                .build();
        
        when(productService.findById(scenario.productId())).thenReturn(product);
        
        if (scenario.expectedType().equals("description")) {
            when(aiService.generateDescription(anyString(), anyString())).thenReturn("Descrição Mockada");
            
            mockMvc.perform(post("/api/products/" + scenario.productId() + "/ai-descriptions")
                    .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().is(scenario.expectedStatus()))
                    .andExpect(jsonPath("$.description").value("Descrição Mockada"));
                    
        } else {
            if (scenario.imageUrl() != null) {
                when(aiService.removeImageBackground(anyString())).thenReturn("new-image-url.jpg");
            }
            
            var result = mockMvc.perform(post("/api/products/" + scenario.productId() + "/ai-background-removals")
                    .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().is(scenario.expectedStatus()));
            
            if (scenario.expectedStatus() == 200) {
                result.andExpect(jsonPath("$.newImageUrl").value("new-image-url.jpg"));
            }
        }
    }
}
