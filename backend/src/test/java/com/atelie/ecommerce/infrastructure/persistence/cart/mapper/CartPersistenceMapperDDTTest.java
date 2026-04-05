package com.atelie.ecommerce.infrastructure.persistence.cart.mapper;

import com.atelie.ecommerce.domain.cart.model.CartItem;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@SpringBootTest
class CartPersistenceMapperDDTTest {

    @Autowired
    private CartPersistenceMapper mapper;

    @Nested
    @DisplayName("Validação de Imagem do Item (Best Image Logic) - DDT")
    class ImageMapping {
        
        @ParameterizedTest(name = "{0}")
        @MethodSource("provideImageScenarios")
        void mapBestImageUrl_Scenarios(MappingScenario scenario) {
            CartItem item = mapper.toDomainItem(scenario.entity());
            assertEquals(scenario.expectedImageUrl(), item.getImageUrl());
        }

        static Stream<MappingScenario> provideImageScenarios() {
            // Cenário 1: Imagem na Variante (Prioridade 1)
            ProductVariantEntity v1 = mock(ProductVariantEntity.class);
            when(v1.getImages()).thenReturn(List.of("variant_img.jpg"));
            
            ProductEntity p1 = mock(ProductEntity.class);
            when(p1.getImageUrl()).thenReturn("prod_img.jpg");
            
            CartItemEntity e1 = new CartItemEntity();
            e1.setVariant(v1);
            e1.setProduct(p1);

            // Cenário 2: Sem imagem na variante, usa imagem do produto (Fallback)
            ProductVariantEntity v2 = mock(ProductVariantEntity.class);
            when(v2.getImages()).thenReturn(Collections.emptyList());
            when(v2.getImageUrl()).thenReturn(null);
            
            ProductEntity p2 = mock(ProductEntity.class);
            when(p2.getImageUrl()).thenReturn("prod_fallback.jpg");
            
            CartItemEntity e2 = new CartItemEntity();
            e2.setVariant(v2);
            e2.setProduct(p2);

            // Cenário 3: Tudo nulo
            CartItemEntity e3 = new CartItemEntity();

            return Stream.of(
                new MappingScenario("T01: [CF] Prioriza imagem da variante", e1, "variant_img.jpg"),
                new MappingScenario("T02: [CF] Fallback para imagem do produto", e2, "prod_fallback.jpg"),
                new MappingScenario("T03: [BC] Retorna null quando nada existe", e3, null)
            );
        }
    }

    record MappingScenario(String description, CartItemEntity entity, String expectedImageUrl) {}
}
