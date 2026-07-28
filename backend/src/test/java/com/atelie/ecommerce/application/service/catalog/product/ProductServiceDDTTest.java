package com.atelie.ecommerce.application.service.catalog.product;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Category;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.DuplicateResourceException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaCleanupRegistrar;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;

/**
 * Suite de Teste DDT Consolidada para ProductService.
 * Unifica cenários de Business, Segurança, Cobertura e Integridade.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductServiceDDTTest {

	@Mock
	private ProductGateway productGateway;
	@Mock
	private CategoryGateway categoryGateway;
	@Mock
	private ApplicationEventPublisher eventPublisher;
	@Mock
	private InventoryService inventoryService;
	@Mock
	private ProductPersistenceMapper persistenceMapper;
	@Mock
	private MediaStorageProvider storageProvider;
	@Mock
	private AiContentService aiService;
    @Mock
    private JpaProductVariantRepository variantRepository;
    @Mock
    private EntityManager entityManager;
    @Mock
    private SecurityValidator securityValidator;
    @Mock
    private com.atelie.ecommerce.infrastructure.persistence.review.JpaReviewRepository reviewRepository;
    @Mock
    private MediaCleanupRegistrar mediaCleanupRegistrar;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productGateway, categoryGateway, storageProvider, eventPublisher,
                inventoryService, persistenceMapper, entityManager, aiService, securityValidator, variantRepository,
                reviewRepository, mediaCleanupRegistrar, new VariantSlugGenerator(variantRepository));

		setupDefaultMocks();
	}

	private void setupDefaultMocks() {
		lenient().when(securityValidator.sanitizeHtml(any())).thenAnswer(invocation -> {
			String input = invocation.getArgument(0, String.class);
			if (input == null) return null;
			return input.replace("<script>alert('xss')</script>", "")
					.replace("<iframe src='bad'></iframe>", "")
					.replace("<script>bad()</script>", "");
		});

		lenient().when(productGateway.save(any(ProductEntity.class)))
				.thenAnswer(invocation -> {
					ProductEntity entity = invocation.getArgument(0, ProductEntity.class);
					if (entity.getId() == null) entity.setId(UUID.randomUUID());
					return entity;
				});

		lenient().when(persistenceMapper.toDomain(any())).thenAnswer(inv -> {
			ProductEntity entity = inv.getArgument(0);
			if (entity == null) return null;
			return Product.builder()
					.id(entity.getId())
					.title(entity.getTitle())
					.description(entity.getDescription())
					.price(entity.getPrice())
					.weight(entity.getWeight())
					.height(entity.getHeight())
					.parentVariantId(entity.getParentVariantId())
					.variants(entity.getVariants() != null ? entity.getVariants().stream().map(v -> 
						ProductVariant.builder()
								.id(v.getId())
								.sku(v.getSku())
								.title(v.getTitle())
								.price(v.getPrice())
								.stock(v.getStock())
								.isMain(v.getIsMain())
								.weight(v.getWeight())
								.height(v.getHeight())
								.media(v.getMedia() != null ? v.getMedia().stream().map(m -> 
									ProductMedia.builder().url(m.getUrl()).type(m.getType()).isMain(m.getIsCover()).build()
								).toList() : List.of())
								.build()
					).toList() : List.of())
					.build();
		});

		lenient().when(persistenceMapper.toEntityVariant(any())).thenAnswer(inv -> {
			ProductVariant v = inv.getArgument(0);
			ProductVariantEntity e = new ProductVariantEntity();
			e.setId(v.getId() != null ? v.getId() : UUID.randomUUID());
			e.setSku(v.getSku());
			e.setTitle(v.getTitle());
			e.setDescription(v.getDescription());
			e.setPrice(v.getPrice());
			e.setOriginalPrice(v.getOriginalPrice());
			e.setStock(v.getStock());
			e.setIsMain(v.getIsMain());
			e.setWeight(v.getWeight());
			e.setHeight(v.getHeight());
			e.setColor(v.getColor());
			e.setSize(v.getSize());
			e.setActive(v.getActive());
			return e;
		});

		lenient().when(persistenceMapper.toEntity(any())).thenAnswer(inv -> {
			Product p = inv.getArgument(0);
			ProductEntity e = new ProductEntity();
			e.setId(p.getId());
			e.setTitle(p.getTitle());
			e.setDescription(p.getDescription());
			e.setWeight(p.getWeight());
			e.setHeight(p.getHeight());
			return e;
		});
	}

	// --- FIND BY ID DDT ---

	@DisplayName("DDT: Busca de Produto")
	@ParameterizedTest(name = "{0}: findById({1})")
	@MethodSource("provideFindByIdTestCases")
	void findById_DDT(String scenario, UUID id, Class<? extends Throwable> expectedException, String expectedTitle) {
		if (expectedException == NotFoundException.class) {
			when(productGateway.findById(id)).thenReturn(Optional.empty());
		} else {
			Product product = Product.builder().id(id).title(expectedTitle).build();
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
		return Stream.of(
				Arguments.of("CF-Sucesso", validId, null, "Produto Encontrado"),
				Arguments.of("FE-NaoEncontrado", UUID.randomUUID(), NotFoundException.class, null)
		);
	}

	// --- MAIN DISPATCHER DDT ---

	record ServiceScenario(
			String id, 
			String description, 
			String operation,
			Product request,
			Map<String, Object> patchUpdates,
			Class<? extends Throwable> expectedException,
			String expectedError,
			int expectedInventoryCalls
	) {}

	@ParameterizedTest
	@MethodSource("productServiceScenarios")
	@DisplayName("DDT: Operações Gerais de ProductService")
	void productService_Dispatcher_DDT(ServiceScenario scenario) {
		try {
			switch (scenario.operation()) {
				case "CREATE" -> testCreate(scenario);
				case "UPDATE" -> testUpdate(scenario);
				case "PATCH" -> testPatch(scenario);
				case "SEARCH" -> testSearch(scenario);
				case "DELETE" -> testDelete(scenario);
				case "TOGGLE" -> testToggle(scenario);
				case "IMAGE_URL" -> testImageUrl(scenario);
				default -> fail("Operação desconhecida: " + scenario.operation());
			}

            verify(inventoryService, times(scenario.expectedInventoryCalls())).addMovement(any(), any(), anyInt(), any(), eq("ProductService"));

			if (scenario.expectedException() != null) {
				fail("Deveria ter lançado " + scenario.expectedException().getSimpleName());
			}
		} catch (Exception e) {
			if (scenario.expectedException() == null) {
				fail("Não deveria ter falhado: " + e.getMessage());
			}
			assertTrue(scenario.expectedException().isInstance(e), "Exceção inesperada: " + e.getClass().getSimpleName());
			if (scenario.expectedError() != null) {
				assertTrue(e.getMessage().toLowerCase().contains(scenario.expectedError().toLowerCase()));
			}
		}
	}

	private void testCreate(ServiceScenario scenario) {
		if (scenario.request().getCategoryId() != null) {
			when(categoryGateway.findById(scenario.request().getCategoryId()))
					.thenReturn(Optional.of(Category.builder().id(scenario.request().getCategoryId()).active(true).build()));
		}
		
		MultipartFile[] files = null;
		if (scenario.id().equals("S_CREATE_FILES")) {
			MultipartFile file = mock(MultipartFile.class);
			when(file.isEmpty()).thenReturn(false);
			when(storageProvider.upload(any(MultipartFile.class))).thenReturn("http://cloud.com/img.jpg");
			files = new MultipartFile[]{file};
		}

		productService.saveProduct(scenario.request(), files);
	}

	private void testUpdate(ServiceScenario scenario) {
		UUID id = scenario.request().getId();
		ProductEntity existing = new ProductEntity();
		existing.setId(id);
		existing.setVariants(new ArrayList<>());
		
		if (scenario.id().equals("S_UPDATE_SURGICAL")) {
			UUID vId = scenario.request().getVariants().get(0).getId();
			ProductVariantEntity ve = new ProductVariantEntity();
			ve.setId(vId);
			ve.setStock(10);
			existing.getVariants().add(ve);
		}

		if (scenario.expectedException() == NotFoundException.class) {
			when(productGateway.findByIdWithLock(id)).thenReturn(Optional.empty());
		} else {
			when(productGateway.findByIdWithLock(id)).thenReturn(Optional.of(existing));
		}
		productService.updateProduct(id, scenario.request(), null);
	}

	private void testPatch(ServiceScenario scenario) {
		UUID id = (UUID) scenario.patchUpdates().get("id");
		ProductEntity entity = new ProductEntity();
		entity.setId(id);
		when(productGateway.findByIdWithLock(id)).thenReturn(Optional.of(entity));
		
		productService.patchProduct(id, scenario.patchUpdates());
	}

	private void testSearch(ServiceScenario scenario) {
		Pageable p = PageRequest.of(0, 10);
		String query = (String) scenario.patchUpdates().get("query");
		UUID catId = (UUID) scenario.patchUpdates().get("catId");
		
		if (query != null && !query.isBlank()) {
			when(productGateway.fullTextSearch(eq(query), any())).thenReturn(Page.empty());
			productService.searchProducts(query, p);
		} else if (catId != null) {
			when(productGateway.findByActiveTrueAndCategoryId(eq(catId), any())).thenReturn(Page.empty());
			productService.searchAndFilterProducts(null, catId, null, p);
		} else {
			when(productGateway.findByActiveTrue(p)).thenReturn(Page.empty());
			productService.searchProducts(null, p);
		}
	}

	private void testDelete(ServiceScenario scenario) {
		UUID id = scenario.request().getId();
		ProductEntity entity = new ProductEntity();
		entity.setId(id);
		when(productGateway.findEntityById(id)).thenReturn(Optional.of(entity));
		productService.deleteProduct(id);
		verify(productGateway).delete(entity);
	}

	private void testToggle(ServiceScenario scenario) {
		UUID id = scenario.request().getId();
		ProductEntity entity = new ProductEntity();
		entity.setId(id);
		entity.setActive(true);
		when(productGateway.findEntityById(id)).thenReturn(Optional.of(entity));
		when(productGateway.findById(id)).thenReturn(Optional.of(Product.builder().build()));
		
		if (scenario.id().contains("ALERT")) productService.toggleAlert(id);
		else productService.toggleProductActive(id);
	}

	private void testImageUrl(ServiceScenario scenario) {
		UUID id = scenario.request().getId();
		ProductEntity entity = new ProductEntity();
		entity.setId(id);
		when(productGateway.findEntityById(id)).thenReturn(Optional.of(entity));
		productService.updateImageUrl(id, "http://new.com");
		assertEquals("http://new.com", entity.getImageUrl());
	}

	static Stream<ServiceScenario> productServiceScenarios() {
		UUID id1 = UUID.randomUUID();
		UUID catId = UUID.randomUUID();
		
		return Stream.of(
			// --- CREATE ---
			new ServiceScenario("S_CREATE_SIMPLE", "Criação simples", "CREATE", 
					Product.builder().title("P1").categoryId(catId).build(), null, null, null, 0),
			new ServiceScenario("S_CREATE_NO_VAR", "Criação sem variantes (gera default)", "CREATE", 
					Product.builder().title("P2").build(), null, null, null, 0),
			new ServiceScenario("S_CREATE_FILES", "Criação com upload", "CREATE", 
					Product.builder().title("P3").build(), null, null, null, 0),
        new ServiceScenario("S_CREATE_DUPE_SKU", "SKU Duplicado no request", "CREATE",
                Product.builder().variants(List.of(
                    ProductVariant.builder().sku("DUPE").build(),
                    ProductVariant.builder().sku("DUPE").build()
                )).build(), null, DuplicateResourceException.class, "duplicado", 0),
        new ServiceScenario("S_CREATE_WITH_STOCK", "Criacao com estoque inicial gera movement IN", "CREATE",
                Product.builder().title("P-COM-ESTOQUE").variants(List.of(
                    ProductVariant.builder().sku("V-STK").stock(15).isMain(true).build()
                )).build(), null, null, null, 1),
        new ServiceScenario("S_CREATE_MULTI_STOCK", "Criacao multi-variante: so variantes com stock>0 geram movement", "CREATE",
                Product.builder().title("P-MULTI").variants(List.of(
                    ProductVariant.builder().sku("V-STK-A").stock(7).isMain(true).size("P").build(),
                    ProductVariant.builder().sku("V-STK-B").stock(3).size("M").build(),
                    ProductVariant.builder().sku("V-ZERO").stock(0).size("G").build()
                )).build(), null, null, null, 2),

			// --- UPDATE ---
			new ServiceScenario("S_UPDATE_NOT_FOUND", "Update produto inexistente", "UPDATE", 
					Product.builder().id(UUID.randomUUID()).build(), null, NotFoundException.class, "não encontrado", 0),
			new ServiceScenario("S_UPDATE_SURGICAL", "Update cirúrgico e estoque", "UPDATE", 
					Product.builder().id(id1).variants(List.of(
						ProductVariant.builder().id(UUID.randomUUID()).sku("V1").stock(20).build()
					)).build(), null, null, null, 0),

			// --- PATCH ---
			new ServiceScenario("S_PATCH_ALL", "Patch de múltiplos campos", "PATCH", null, 
					Map.of("id", id1, "name", "Novo Nome", "price", 99.9), null, null, 0),

			// --- SEARCH ---
			new ServiceScenario("S_SEARCH_QUERY", "Busca por texto", "SEARCH", null, 
					Map.of("query", "teste"), null, null, 0),
			new ServiceScenario("S_SEARCH_CAT", "Busca por categoria", "SEARCH", null, 
					Map.of("catId", catId), null, null, 0),
			new ServiceScenario("S_SEARCH_EMPTY", "Busca vazia (fallback active)", "SEARCH", null, 
					Map.of("query", ""), null, null, 0),

			// --- UTILS ---
			new ServiceScenario("S_DELETE", "Remoção", "DELETE", Product.builder().id(id1).build(), null, null, null, 0),
			new ServiceScenario("S_TOGGLE_ACTIVE", "Ativar/Desativar", "TOGGLE", Product.builder().id(id1).build(), null, null, null, 0),
			new ServiceScenario("S_TOGGLE_ALERT", "Toggle Alerta", "TOGGLE", Product.builder().id(id1).build(), null, null, null, 0),
			new ServiceScenario("S_IMAGE_URL", "Update Image URL", "IMAGE_URL", Product.builder().id(id1).build(), null, null, null, 0)
		);
	}

	// --- INTEGRITY & COVER TESTS ---

	@Test
	@DisplayName("Integridade: Impedir variantes com mesma combinação de título, cor e tamanho")
	void shouldPreventDuplicateVariantAttributes() {
		ProductVariant v1 = ProductVariant.builder().sku("V1").title("Camisa").color("Azul").size("M").build();
		ProductVariant v2 = ProductVariant.builder().sku("V2").title("Camisa").color("Azul").size("M").build();
		Product product = Product.builder().variants(List.of(v1, v2)).build();

		assertThrows(DuplicateResourceException.class, () -> productService.saveProduct(product, null));
	}

	@Test
	@DisplayName("Integridade: Herança de dimensões do pai")
	void shouldInheritDimensionsFromParent() {
		BigDecimal weight = new BigDecimal("2.5");
		ProductVariant variant = ProductVariant.builder().sku("V1").weight(null).build();
		Product product = Product.builder().weight(weight).variants(List.of(variant)).build();
		
		when(categoryGateway.findById(any())).thenReturn(Optional.of(Category.builder().active(true).build()));
		
		Product saved = productService.saveProduct(product, null);
		// Verificamos via captor ou se o mapper foi chamado corretamente.
		// No nosso mock simplificado, o mapper não faz a herança (quem faz é o service).
		// atLeastOnce(): o service chama save() duas vezes (entity + pós-sync de mídias).
		verify(productGateway, atLeastOnce()).save(argThat((ProductEntity p) -> p.getVariants().get(0).getWeight().equals(weight)));
	}

	@Test
	@DisplayName("Integridade: Unicidade de capa (Cover Uniqueness)")
	void shouldMaintainSingleCoverPerVariant() {
		List<ProductMedia> medias = List.of(
			ProductMedia.builder().url("1.jpg").isMain(true).type("IMAGE").build(),
			ProductMedia.builder().url("2.jpg").isMain(true).type("IMAGE").build()
		);
		ProductVariant v = ProductVariant.builder().sku("V1").media(medias).build();
		Product p = Product.builder().variants(List.of(v)).build();

		productService.saveProduct(p, null);

		// atLeastOnce(): o service chama save() duas vezes (entity + pós-sync de mídias).
		verify(productGateway, atLeastOnce()).save(argThat((ProductEntity entity) -> {
			long covers = entity.getVariants().get(0).getMedia().stream().filter(ProductMediaEntity::getIsCover).count();
			return covers == 1;
		}));
	}

	@Test
	@DisplayName("Segurança: Sanitização de HTML na descrição")
	void shouldSanitizeDescription() {
		String malicious = "Safe <script>alert('xss')</script>";
		Product p = Product.builder().description(malicious).build();

		productService.saveProduct(p, null);

		// atLeastOnce(): o service chama save() duas vezes (entity + pós-sync de mídias).
		verify(productGateway, atLeastOnce()).save(argThat((ProductEntity entity) -> !entity.getDescription().contains("<script>")));
	}
}
