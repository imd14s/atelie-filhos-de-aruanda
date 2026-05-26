package com.atelie.ecommerce.application.service.catalog.product;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaCleanupRegistrar;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("[DDT] ProductVariantService - Delete scenarios")
public class ProductVariantServiceDDTTest {

    @Mock
    private JpaProductRepository productRepository;
    @Mock
    private JpaProductVariantRepository variantRepository;
    @Mock
    private GtinGeneratorService gtinGenerator;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private ProductPersistenceMapper persistenceMapper;
    @Mock
    private SecurityValidator securityValidator;
    @Mock
    private MediaCleanupRegistrar mediaCleanupRegistrar;

    private ProductVariantService service;

    private static final UUID PRODUCT_ID = UUID.randomUUID();
    private static final UUID VARIANT_ID = UUID.randomUUID();
    private static final UUID OTHER_VARIANT_ID = UUID.randomUUID();

    /**
     * Record representing a single delete scenario for data-driven testing.
     *
     * @param testId            unique scenario identifier
     * @param description       human-readable scenario description
     * @param productExists     whether the product exists in the repository
     * @param variantExists     whether the variant exists in the repository
     * @param variantBelongsToProduct whether the variant belongs to the product
     * @param totalVariants     total number of variants for the product
     * @param variantIsMain     whether the variant being deleted is the main variant
     * @param hasMediaUrls      whether the variant has media URLs to clean up
     * @param expectedException expected exception class, or null if no exception
     * @param shouldCallResetMain whether resetMainVariant should be called
     * @param shouldCallCleanup whether media cleanup should be scheduled
     */
    record DeleteScenario(
            String testId,
            String description,
            boolean productExists,
            boolean variantExists,
            boolean variantBelongsToProduct,
            int totalVariants,
            boolean variantIsMain,
            boolean hasMediaUrls,
            Class<? extends Exception> expectedException,
            boolean shouldCallResetMain,
            boolean shouldCallCleanup) {
    }

    static Stream<DeleteScenario> deleteScenarios() {
        return Stream.of(
                new DeleteScenario("T01", "[CF] Happy path - delete variant, returns void",
                        true, true, true, 3, false, true,
                        null, false, true),
                new DeleteScenario("T02", "[FE] Product not found - NotFoundException",
                        false, true, true, 1, false, false,
                        NotFoundException.class, false, false),
                new DeleteScenario("T03", "[FE] Variant not found - NotFoundException",
                        true, false, true, 1, false, false,
                        NotFoundException.class, false, false),
                new DeleteScenario("T04", "[FE] Deleting the only variant - ConflictException",
                        true, true, true, 1, true, false,
                        ConflictException.class, false, false),
                new DeleteScenario("T05", "[CF] Deleting main variant with others - auto-promotes, resetMainVariant called",
                        true, true, true, 3, true, true,
                        null, true, true),
                new DeleteScenario("T06", "[CF] Deleting non-main variant - no auto-promotion",
                        true, true, true, 3, false, true,
                        null, false, true),
                new DeleteScenario("T07", "[CF] Media cleanup is scheduled for variant media URLs",
                        true, true, true, 2, false, true,
                        null, false, true)
        );
    }

    @BeforeEach
    void setUp() {
        service = new ProductVariantService(
                productRepository,
                variantRepository,
                gtinGenerator,
                inventoryService,
                persistenceMapper,
                securityValidator,
                mediaCleanupRegistrar);
    }

    /**
     * Executes each delete scenario, verifying expected behavior including
     * exception types, resetMainVariant calls, media cleanup scheduling,
     * and variant deletion.
     *
     * @param scenario the typed delete scenario to execute
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("deleteScenarios")
    @DisplayName("DDT - Delete variant scenarios")
    void deleteScenarios_DDT(DeleteScenario scenario) {
        UUID productId = PRODUCT_ID;
        UUID variantId = VARIANT_ID;

        ProductEntity product = new ProductEntity();
        product.setId(productId);
        product.setActive(true);

        ProductVariantEntity variantEntity = new ProductVariantEntity();
        variantEntity.setId(variantId);
        variantEntity.setIsMain(scenario.variantIsMain());
        variantEntity.setProduct(scenario.variantBelongsToProduct() ? product : new ProductEntity());

        if (scenario.hasMediaUrls()) {
            ProductMediaEntity media = ProductMediaEntity.builder()
                    .url("https://storage.example.com/media/img-" + scenario.testId() + ".jpg")
                    .type("IMAGE")
                    .isCover(true)
                    .sortOrder(0)
                    .build();
            variantEntity.setMedia(new LinkedHashSet<>(List.of(media)));
        } else {
            variantEntity.setMedia(new LinkedHashSet<>());
        }

        if (scenario.productExists()) {
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        } else {
            when(productRepository.findById(productId)).thenReturn(Optional.empty());
        }

        if (scenario.variantExists()) {
            when(variantRepository.findById(variantId)).thenReturn(Optional.of(variantEntity));
        } else {
            when(variantRepository.findById(variantId)).thenReturn(Optional.empty());
        }

        List<ProductVariantEntity> variantList = buildVariantList(scenario, product);
        when(variantRepository.findByProductId(productId)).thenReturn(variantList);

        doNothing().when(variantRepository).resetMainVariant(productId);
        doNothing().when(variantRepository).delete(any(ProductVariantEntity.class));
        doNothing().when(mediaCleanupRegistrar).scheduleCleanup(anyCollection());

        if (scenario.expectedException() != null) {
            Exception caught = assertThrows(scenario.expectedException(), () ->
                    service.delete(productId, variantId));
            return;
        }

        service.delete(productId, variantId);

        verify(variantRepository).delete(variantEntity);

        if (scenario.shouldCallResetMain()) {
            verify(variantRepository).resetMainVariant(productId);
        } else {
            verify(variantRepository, never()).resetMainVariant(any());
        }

        if (scenario.shouldCallCleanup()) {
            verify(mediaCleanupRegistrar).scheduleCleanup(anyCollection());
        } else {
            verify(mediaCleanupRegistrar, never()).scheduleCleanup(anyCollection());
        }
    }

    /**
     * Builds a list of variant entities for the given scenario to simulate
     * the product's current variants in the repository.
     *
     * @param scenario the scenario defining how many variants exist and their properties
     * @param product  the parent product entity
     * @return list of ProductVariantEntity matching the scenario configuration
     */
    private List<ProductVariantEntity> buildVariantList(DeleteScenario scenario, ProductEntity product) {
        List<ProductVariantEntity> variantList = new ArrayList<>();

        ProductVariantEntity targetVariant = new ProductVariantEntity();
        targetVariant.setId(VARIANT_ID);
        targetVariant.setProduct(product);
        targetVariant.setIsMain(scenario.variantIsMain());
        targetVariant.setMedia(scenario.hasMediaUrls()
                ? new LinkedHashSet<>(List.of(ProductMediaEntity.builder()
                        .url("https://storage.example.com/media/img-" + scenario.testId() + ".jpg")
                        .type("IMAGE").isCover(true).sortOrder(0).build()))
                : new LinkedHashSet<>());
        variantList.add(targetVariant);

        for (int index = 1; index < scenario.totalVariants(); index++) {
            ProductVariantEntity otherVariant = new ProductVariantEntity();
            otherVariant.setId(index == 1 ? OTHER_VARIANT_ID : UUID.randomUUID());
            otherVariant.setProduct(product);
            otherVariant.setIsMain(false);
            otherVariant.setMedia(new LinkedHashSet<>());
            variantList.add(otherVariant);
        }

        return variantList;
    }
}
