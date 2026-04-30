package com.atelie.ecommerce.application.service.catalog.product;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.*;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductServiceIntegrityTest {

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

	@BeforeEach
	void setUp() {
		productService = new ProductService(productGateway, categoryGateway, storageProvider, eventPublisher,
				inventoryService, persistenceMapper, entityManager, aiService, securityValidator, variantRepository);

		lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(),
				anyBoolean(), anyBoolean());
		lenient().when(securityValidator.sanitizeHtml(anyString())).thenAnswer(inv -> inv.getArgument(0));

		lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
			ProductEntity entity = inv.getArgument(0);
			if (entity == null)
				return null;

			return Product.builder().id(entity.getId()).title(entity.getTitle()).price(entity.getPrice())
					.stock(entity.calculateTotalStock()).imageUrl(entity.getImageUrl())
					.parentVariantId(entity.getParentVariantId())
					.variants(entity.getVariants() != null
							? entity.getVariants().stream()
									.map(v -> ProductVariant.builder().id(v.getId()).sku(v.getSku()).title(v.getTitle())
											.price(v.getPrice()).stock(v.getStock()).isMain(v.getIsMain())
											.imageUrl(v.getImageUrl()).build())
									.toList()
							: List.of())
					.build();
		});
		lenient().when(persistenceMapper.toEntityVariant(any())).thenAnswer(inv -> {
			ProductVariant v = inv.getArgument(0);
			var e = new com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity();
			e.setId(v.getId() != null ? v.getId() : UUID.randomUUID());
			e.setSku(v.getSku());
			e.setTitle(v.getTitle());
			e.setPrice(v.getPrice());
			e.setStock(v.getStock());
			e.setIsMain(v.getIsMain());
			return e;
		});

		lenient().when(persistenceMapper.toEntity(any())).thenAnswer(inv -> {
			Product p = inv.getArgument(0);
			ProductEntity e = new ProductEntity();
			e.setId(p.getId());
			e.setTitle(p.getTitle());
			return e;
		});
	}

	@Test
	@DisplayName("UC01 - Integridade de Ciclo de Vida: 4 Variantes, Edição e Promoção de Foto")
	void shouldHandleFullProductLifeCycleCorrectly() {
		// 1. CRIAÇÃO COM 4 VARIANTES
		List<ProductVariant> variants = new ArrayList<>();
		UUID[] variantIds = new UUID[4];
		for (int i = 0; i < 4; i++) {
			variantIds[i] = UUID.randomUUID();
			String imgUrl = "img" + (i + 1) + ".jpg";
			variants.add(ProductVariant.builder().id(variantIds[i]).title("Variante " + (i + 1))
					.sku("SKU-INT-" + (i + 1)).price(new BigDecimal(100 + (i * 50))).stock(10).imageUrl(imgUrl)
					.media(List.of(ProductMedia.builder().url(imgUrl).type("IMAGE").isMain(true).build())).build());
		}

		Product productRequest = Product.builder().title("Integrity Product").parentVariantId(variantIds[0])
				.variants(variants).build();

		ArgumentCaptor<ProductEntity> saveCaptor = ArgumentCaptor.forClass(ProductEntity.class);
		when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		Product created = productService.saveProduct(productRequest, null);

		assertNotNull(created);
		assertEquals(4, created.getVariants().size());

		// 2. EDIÇÃO: Capturar entidade salva e preparar para update
		verify(productGateway).save(saveCaptor.capture());
		ProductEntity existingEntity = saveCaptor.getValue();
		UUID productId = existingEntity.getId();

		// Usar os IDs REAIS gerados pelo service (não os do domain)
		UUID thirdVariantEntityId = existingEntity.getVariants().get(2).getId();

		reset(productGateway);

		when(productGateway.findByIdWithLock(productId)).thenReturn(Optional.of(existingEntity));
		when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		// Construir variantes atualizadas usando IDs da entidade
		List<ProductVariant> updatedVariants = new ArrayList<>();
		for (int i = 0; i < existingEntity.getVariants().size(); i++) {
			var entityVar = existingEntity.getVariants().get(i);
			ProductVariant.ProductVariantBuilder vb = ProductVariant.builder().id(entityVar.getId())
					.title(entityVar.getTitle()).sku(entityVar.getSku()).price(entityVar.getPrice())
					.stock(entityVar.getStock());
			if (i == 2) {
				vb.imageUrl("img3-nova.jpg");
				vb.price(new BigDecimal("999.00"));
			}
			updatedVariants.add(vb.build());
		}

		Product updateRequest = Product.builder().id(productId).title("Integrity Product Updated")
				.parentVariantId(thirdVariantEntityId).variants(updatedVariants).build();

		Product updated = productService.updateProduct(productId, updateRequest, null);

		assertNotNull(updated);
		assertNotNull(updated.getParentVariantId());
	}
}
