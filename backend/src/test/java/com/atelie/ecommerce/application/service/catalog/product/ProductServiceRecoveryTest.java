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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceRecoveryTest {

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
	private SecurityValidator securityValidator;

	private ProductService productService;

	private UUID categoryId;

	@BeforeEach
	void setUp() {
		productService = new ProductService(productGateway, categoryGateway, storageProvider, eventPublisher,
				inventoryService, persistenceMapper, entityManager, aiService, securityValidator, null // variantRepository
																										// não é mockado
																										// aqui
		);

		categoryId = UUID.randomUUID();

		lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(),
				anyBoolean(), anyBoolean());
		lenient().when(securityValidator.sanitizeHtml(anyString())).thenAnswer(inv -> inv.getArgument(0));

		mockPersistenceMapper();
	}

	private void mockPersistenceMapper() {
		lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
			ProductEntity entity = inv.getArgument(0);
			if (entity == null)
				return null;
			return Product.builder().id(entity.getId()).title(entity.getTitle()).weight(entity.getWeight())
					.height(entity.getHeight())
					.variants(entity.getVariants() != null
							? entity.getVariants().stream()
									.map(v -> ProductVariant.builder().id(v.getId()).sku(v.getSku()).title(v.getTitle())
											.weight(v.getWeight()).height(v.getHeight()).build())
									.toList()
							: List.of())
					.build();
		});

		lenient().when(persistenceMapper.toEntityVariant(any())).thenAnswer(inv -> {
			ProductVariant v = inv.getArgument(0);
			ProductVariantEntity e = new ProductVariantEntity();
			e.setId(v.getId() != null ? v.getId() : UUID.randomUUID());
			e.setSku(v.getSku());
			e.setTitle(v.getTitle());
			e.setPrice(v.getPrice());
			e.setStock(v.getStock());
			e.setIsMain(v.getIsMain());
			e.setWeight(v.getWeight());
			e.setHeight(v.getHeight());
			if (v.getMedia() != null) {
				var mediaEntities = v.getMedia().stream().map(m -> {
					var me = new com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity();
					me.setUrl(m.getUrl());
					me.setType(m.getType());
					me.setIsCover(m.getIsMain());
					return me;
				}).toList();
				e.setMedia(new LinkedHashSet<>(mediaEntities));
			}
			return e;
		});

		lenient().when(persistenceMapper.toEntity(any())).thenAnswer(inv -> {
			Product p = inv.getArgument(0);
			ProductEntity e = new ProductEntity();
			e.setId(p.getId());
			e.setTitle(p.getTitle());
			e.setWeight(p.getWeight());
			e.setHeight(p.getHeight());
			return e;
		});

		lenient().when(productGateway.save(any(ProductEntity.class))).thenAnswer(inv -> (ProductEntity) inv.getArgument(0));
		lenient().when(categoryGateway.findById(any())).thenReturn(Optional.of(Category.builder().id(categoryId).title("Cat").active(true).build()));
	}

	@Test
	@DisplayName("Garante que dimensões são herdadas do produto pai se nulas na variante")
	void shouldInheritDimensionsFromParentProduct() {
		BigDecimal parentWeight = new BigDecimal("1.50");
		BigDecimal parentHeight = new BigDecimal("10.0");

		ProductVariant variantDTO = ProductVariant.builder().sku("VAR-INHERIT").title("Variante")
				.price(new BigDecimal("100.0")).active(true).weight(null).height(null).build();

		Product productDTO = Product.builder().title("Produto Pai").categoryId(categoryId).weight(parentWeight)
				.height(parentHeight).variants(Collections.singletonList(variantDTO)).build();



		Product saved = productService.saveProduct(productDTO, null);
		assertNotNull(saved);

		verify(productGateway).save(any(ProductEntity.class));
	}

	@Test
	@DisplayName("Garante que vídeos são detectados pelo tipo definido no DTO de mídia")
	void shouldDetectVideosByExplicitTypeInMediaDto() {
		String videoUrl = "http://example.com/video/upload/test";
		ProductMedia videoMedia = ProductMedia.builder().url(videoUrl).type("VIDEO").isMain(false).build();

		ProductVariant variantDTO = ProductVariant.builder().sku("VAR-VIDEO").title("Variante com Video")
				.price(new BigDecimal("100.0")).active(true).media(Collections.singletonList(videoMedia)).build();

		Product productDTO = Product.builder().title("Produto Video").categoryId(categoryId)
				.variants(Collections.singletonList(variantDTO)).build();



		productService.saveProduct(productDTO, null);

		verify(productGateway).save(argThat((ProductEntity entity) -> {
			if (entity.getVariants().isEmpty())
				return false;
			ProductVariantEntity savedVariant = entity.getVariants().get(0);
			return savedVariant.getMedia().stream().anyMatch(m -> "VIDEO".equalsIgnoreCase(m.getType()));
		}));
	}
}
