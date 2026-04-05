package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.application.service.ai.AiContentService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductGateway productGateway;
    @Mock private CategoryGateway categoryGateway;
    @Mock private JpaServiceProviderRepository providerRepository;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private InventoryService inventoryService;
    @Mock private ProductPersistenceMapper persistenceMapper;
    @Mock private EntityManager entityManager;
    @Mock private AiContentService aiService;

    @InjectMocks
    private ProductService productService;

    private UUID categoryId;

    @BeforeEach
    void setUp() {
        categoryId = UUID.randomUUID();
        lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
            ProductEntity entity = inv.getArgument(0);
            if (entity == null) return null;
            
            return Product.builder()
                .id(entity.getId())
                .name(entity.getName())
                .price(entity.getPrice())
                .stockQuantity(entity.calculateTotalStockQuantity())
                .imageUrl(entity.getImageUrl())
                .variants(entity.getVariants() != null ? entity.getVariants().stream()
                    .map(v -> ProductVariant.builder()
                        .id(v.getId())
                        .sku(v.getSku())
                        .name(v.getName())
                        .price(v.getPrice())
                        .stockQuantity(v.getStockQuantity())
                        .isMain(v.getIsMain())
                        .build())
                    .toList() : List.of())
                .build();
        });
    }

    @DisplayName("DDT: Busca de Produto - Matriz de Integridade")
    @ParameterizedTest(name = "{0}: findById({1}) deve resultar em {2}")
    @MethodSource("provideFindByIdTestCases")
    void findById_DDT(String scenario, UUID id, Class<? extends Throwable> expectedException, String expectedName) {
        // Arrange
        if (expectedException == NotFoundException.class) {
            when(productGateway.findById(id)).thenReturn(Optional.empty());
        } else {
            Product product = Product.builder().id(id).name(expectedName).build();
            when(productGateway.findById(id)).thenReturn(Optional.of(product));
        }

        // Act & Assert
        if (expectedException != null) {
            assertThrows(expectedException, () -> productService.findById(id));
        } else {
            Product result = productService.findById(id);
            assertNotNull(result);
            assertEquals(expectedName, result.getName());
        }
    }

    private static Stream<Arguments> provideFindByIdTestCases() {
        UUID validId = UUID.randomUUID();
        return Stream.of(
            Arguments.of("CF-Sucesso", validId, null, "Produto Teste"),
            Arguments.of("FE-NaoEncontrado", UUID.randomUUID(), NotFoundException.class, null)
        );
    }

    @DisplayName("DDT: Salvamento de Produto - Matriz de Regras de Negócio")
    @ParameterizedTest(name = "{0}: save({1}) deve resultar em {2}")
    @MethodSource("provideSaveProductTestCases")
    void saveProduct_DDT(String scenario, String productName, List<ProductVariant> variants, Class<? extends Throwable> expectedException) {
        // Arrange
        Product request = Product.builder()
                .name(productName)
                .variants(variants)
                .build();

        if (expectedException == null) {
            when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> {
                ProductEntity e = inv.getArgument(0);
                e.setId(UUID.randomUUID());
                return e;
            });
        }

        // Act & Assert
        if (expectedException != null) {
            assertThrows(expectedException, () -> productService.saveProduct(request, null));
        } else {
            Product result = productService.saveProduct(request, null);
            assertNotNull(result);
            assertEquals(productName, result.getName());
            
            // BC: Herança de Nome
            if (variants != null && !variants.isEmpty()) {
                result.getVariants().forEach(v -> {
                    if (v.getName() == null || v.getName().isBlank()) {
                        assertEquals(productName, v.getName(), "Variante deveria herdar nome do produto");
                    }
                });
            }
        }
    }

    private static Stream<Arguments> provideSaveProductTestCases() {
        return Stream.of(
            Arguments.of("CF-Simples", "Produto A", null, null),
            Arguments.of("BC-HerancaNome", "Produto B", List.of(ProductVariant.builder().sku("SKU-B1").build()), null),
            Arguments.of("BC-MultiplasVariantes", "Produto C", 
                List.of(ProductVariant.builder().sku("SKU-C1").build(), ProductVariant.builder().sku("SKU-C2").build()), null)
        );
    }

    @DisplayName("DDT: Atualização de Produto - Matriz de Estado e Estoque")
    @ParameterizedTest(name = "{0}: update({1}) deve atualizar parentVariantId para {2}")
    @MethodSource("provideUpdateProductTestCases")
    void updateProduct_DDT(String scenario, UUID productId, UUID newParentId, List<ProductVariant> newVariants) {
        // Arrange
        ProductEntity existingEntity = new ProductEntity();
        existingEntity.setId(productId);
        
        // Inicializar com as variantes existentes para que o updateVariants encontre os IDs e não gere novos UUIDs
        List<ProductVariantEntity> existingVariants = new ArrayList<>();
        if (newVariants != null) {
            for (var v : newVariants) {
                if (v.getId() != null) {
                    ProductVariantEntity ve = new ProductVariantEntity();
                    ve.setId(v.getId());
                    ve.setSku(v.getSku());
                    ve.setProduct(existingEntity);
                    existingVariants.add(ve);
                }
            }
        }
        existingEntity.setVariants(existingVariants);
        
        // Mocking para o isolamento do teste de atualização
        when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
        when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Product updateRequest = Product.builder()
                .id(productId)
                .name("Updated Name")
                .parentVariantId(newParentId)
                .variants(newVariants)
                .build();

        // Act
        productService.updateProduct(productId, updateRequest, null);

        // Assert
        assertEquals(newParentId, existingEntity.getParentVariantId(), "ParentVariantId deveria ter sido atualizado");
    }

    private static Stream<Arguments> provideUpdateProductTestCases() {
        UUID pId = UUID.randomUUID();
        UUID v1Id = UUID.randomUUID();
        UUID v2Id = UUID.randomUUID();
        return Stream.of(
            Arguments.of("BC-TrocaPrincipal", pId, v2Id, List.of(
                ProductVariant.builder().id(v1Id).sku("V1").isMain(false).build(),
                ProductVariant.builder().id(v2Id).sku("V2").isMain(true).build()
            ))
        );
    }
}
