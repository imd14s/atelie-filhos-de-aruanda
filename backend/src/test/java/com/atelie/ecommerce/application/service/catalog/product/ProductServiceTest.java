package com.atelie.ecommerce.application.service.catalog.product;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.*;
import java.util.stream.Stream;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductServiceTest {

	@Mock
	private ProductGateway productGateway;
	@Mock
	private CategoryGateway categoryGateway;
	@Mock
	private JpaServiceProviderRepository providerRepository;
	@Mock
	private MediaStorageProvider storageProvider;
	@Mock
	private ApplicationEventPublisher eventPublisher;
	@Mock
	private InventoryService inventoryService;
	@Mock
	private ProductPersistenceMapper persistenceMapper;
	@Mock
	private EntityManager entityManager;
	@Mock
	private AiContentService aiService;
	@Mock
	private JpaProductVariantRepository variantRepository;
	@Mock
	private SecurityValidator securityValidator;

	private ProductService productService;

	private UUID categoryId;

	@BeforeEach
	void setUp() {
		productService = new ProductService(productGateway, categoryGateway, storageProvider, eventPublisher,
				inventoryService, persistenceMapper, entityManager, aiService, securityValidator, variantRepository);

		categoryId = UUID.randomUUID();
		lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(),
				anyBoolean(), anyBoolean());
		lenient().when(securityValidator.sanitizeHtml(anyString())).thenAnswer(inv -> inv.getArgument(0));
	}

	@DisplayName("DDT: Busca de Produto - Matriz de Integridade")
	@ParameterizedTest(name = "{0}: findById({1}) deve resultar em {2}")
	@MethodSource("provideFindByIdTestCases")
	void findById_DDT(String scenario, UUID id, Class<? extends Throwable> expectedException, String expectedTitle) {
		if (expectedException == NotFoundException.class) {
			when(productGateway.findById(id)).thenReturn(Optional.empty());
		} else {
			ProductVariant mainVariant = ProductVariant.builder().id(UUID.randomUUID()).title(expectedTitle).sku("SKU-TEST").build();
			Product product = Product.builder().id(id).variants(List.of(mainVariant)).build();
			when(productGateway.findById(id)).thenReturn(Optional.of(product));
		}

		if (expectedException != null) {
			assertThrows(expectedException, () -> productService.findById(id));
		} else {
			Product result = productService.findById(id);
			assertNotNull(result);
			assertEquals(expectedTitle, result.getTitle());
		}
	}

	private static Stream<Arguments> provideFindByIdTestCases() {
		UUID validId = UUID.randomUUID();
		return Stream.of(Arguments.of("CF-Sucesso", validId, null, "Produto Teste"),
				Arguments.of("FE-NaoEncontrado", UUID.randomUUID(), NotFoundException.class, null));
	}

	@DisplayName("DDT: Salvamento de Produto - Matriz de Regras de Negocio")
	@ParameterizedTest(name = "{0}: save({1}) deve resultar em {2}")
	@MethodSource("provideSaveProductTestCases")
	void saveProduct_DDT(String scenario, String variantTitle, List<ProductVariant> variants,
			Class<? extends Throwable> expectedException) {
		List<ProductVariant> variantsWithTitle = variants != null ? variants : List.of(
			ProductVariant.builder().sku("SKU-AUTO").title(variantTitle != null ? variantTitle : "Produto").price(java.math.BigDecimal.TEN).build()
		);
		Product request = Product.builder().variants(variantsWithTitle).build();

		if (expectedException == null) {
			ProductEntity savedEntity = new ProductEntity();
			savedEntity.setId(UUID.randomUUID());
			when(productGateway.save(any(ProductEntity.class))).thenReturn(savedEntity);
			ProductVariant savedVariant = ProductVariant.builder().id(UUID.randomUUID()).title(variantTitle).sku("SKU-TEST").price(java.math.BigDecimal.TEN).build();
			when(persistenceMapper.toDomain(any(ProductEntity.class)))
					.thenReturn(Product.builder().id(savedEntity.getId()).variants(List.of(savedVariant)).build());
		}

		if (expectedException != null) {
			assertThrows(expectedException, () -> productService.saveProduct(request, null));
		} else {
			Product result = productService.saveProduct(request, null);
			assertNotNull(result);
			assertEquals(variantTitle, result.getTitle());
		}
	}

	private static Stream<Arguments> provideSaveProductTestCases() {
		return Stream.of(Arguments.of("CF-Simples", "Produto A", null, null),
				Arguments.of("BC-HerancaNome", "Produto B", List.of(ProductVariant.builder().sku("SKU-B1").title("Produto B").build()),
						null),
				Arguments.of("BC-MultiplasVariantes", "Produto C",
						List.of(ProductVariant.builder().sku("SKU-C1").title("Produto C - P").build(),
								ProductVariant.builder().sku("SKU-C2").title("Produto C - M").build()),
						null));
	}

	@DisplayName("DDT: Atualizacao de Produto - Matriz de Estado e Estoque")
	@ParameterizedTest(name = "{0}: update({1}) deve atualizar parentVariantId para {2}")
	@MethodSource("provideUpdateProductTestCases")
	void updateProduct_DDT(String scenario, UUID productId, UUID newParentId, List<ProductVariant> newVariants) {
		ProductEntity existingEntity = ProductEntity.builder().id(productId).active(true).build();

		ProductVariant updatedVariant = ProductVariant.builder().id(newParentId).title("Updated Name").sku("SKU-TEST").build();
		when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
		when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));
		when(persistenceMapper.toDomain(any(ProductEntity.class)))
				.thenReturn(Product.builder().id(productId).parentVariantId(newParentId).variants(List.of(updatedVariant)).build());

		Product updateRequest = Product.builder().id(productId).parentVariantId(newParentId)
				.variants(newVariants).build();

		productService.updateProduct(productId, updateRequest, null);

		verify(productGateway).save(any(ProductEntity.class));
		verify(productGateway).findByIdWithLock(productId);
	}

	private static Stream<Arguments> provideUpdateProductTestCases() {
		UUID pId = UUID.randomUUID();
		UUID v1Id = UUID.randomUUID();
		UUID v2Id = UUID.randomUUID();
		return Stream.of(Arguments.of("BC-TrocaPrincipal", pId, v2Id,
				List.of(ProductVariant.builder().id(v1Id).sku("V1").isMain(false).build(),
						ProductVariant.builder().id(v2Id).sku("V2").isMain(true).build())));
	}
}
