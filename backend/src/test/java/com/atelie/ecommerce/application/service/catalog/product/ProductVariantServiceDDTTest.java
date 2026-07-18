package com.atelie.ecommerce.application.service.catalog.product;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.dto.catalog.product.CreateVariantRequest;
import com.atelie.ecommerce.application.dto.catalog.product.UpdateVariantRequest;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.InvalidEntityException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.media.MediaCleanupRegistrar;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductVariantServiceDDTTest {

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

	@Mock
	private VariantSlugGenerator slugGenerator;

	@InjectMocks
	private ProductVariantService productVariantService;

	private UUID existingProductId;

	private static final UUID PRODUCT_ID = UUID.randomUUID();
	private static final UUID VARIANT_ID = UUID.randomUUID();
	private static final UUID OTHER_VARIANT_ID = UUID.randomUUID();

	@BeforeEach
	void setUp() {
		existingProductId = UUID.randomUUID();
		lenient().when(slugGenerator.generate(anyString(), any(), any(), any(), any()))
				.thenAnswer(invocation -> {
					String title = invocation.getArgument(0);
					String color = invocation.getArgument(1);
					String size = invocation.getArgument(2);
					java.util.Set<String> reserved = invocation.getArgument(4);
					String base = com.atelie.ecommerce.core.util.SlugUtil.variantSlugBase(title, color, size);
					String candidate = base;
					int suffix = 1;
					while (reserved != null && reserved.contains(candidate)) {
						suffix++;
						candidate = base + "-" + suffix;
					}
					return candidate;
				});
	}

	record VariantServiceScenario(String testId, String description, boolean productExists, boolean skuExists,
			boolean shouldFail, Class<? extends Exception> expectedException, String expectedMessage,
			boolean addInventoryMovement, Integer initialStock, BigDecimal price) {
	}

	static Stream<VariantServiceScenario> variantServiceScenarios() {
		return Stream.of(
				new VariantServiceScenario("VS01", "[CF] Criar variante com dados completos", true, false, false, null,
						null, true, 10, new BigDecimal("150.00")),
				new VariantServiceScenario("VS02", "[CF] Criar variante com SKU automático", true, false, false, null,
						null, true, 5, new BigDecimal("200.00")),
				new VariantServiceScenario("VS03", "[CF] Criar variante com estoque zero", true, false, false, null,
						null, false, 0, new BigDecimal("100.00")),
				new VariantServiceScenario("VS04", "[CF] Criar variante usando preço do produto pai", true, false,
						false, null, null, true, 10, null),
				new VariantServiceScenario("VS05", "[CF] Criar variante com preço zero válido", true, false, false,
						null, null, true, 100, BigDecimal.ZERO),
				new VariantServiceScenario("VS06", "[FE] Produto pai não encontrado", false, false, true,
						NotFoundException.class, "Produto pai não encontrado", false, 10, new BigDecimal("150.00")),
				new VariantServiceScenario("VS07", "[FE] SKU duplicado (fornecido pelo usuário)", true, true, true,
						ConflictException.class, "SKU já existe", false, 10, new BigDecimal("150.00")),
				new VariantServiceScenario("VS08", "[BC] GTIN automático gerado", true, false, false, null, null, true,
						10, new BigDecimal("150.00")),
				new VariantServiceScenario("VS09", "[BC] Stock inicial nulo usa zero", true, false, false, null, null,
						false, null, new BigDecimal("150.00")),
				new VariantServiceScenario("VS10", "[BC] Preço negativo", true, false, false, null, null, true, 10,
						new BigDecimal("-10.00")),
				new VariantServiceScenario("VS11", "[SI] Path traversal no SKU", true, false, true,
						InvalidEntityException.class, "Path Traversal detectado", false, 10, new BigDecimal("150.00")),
				new VariantServiceScenario("VS12", "[SI] SQL Injection no GTIN", true, false, true,
						InvalidEntityException.class, "SQL Injection detectado", false, 10, new BigDecimal("150.00")));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("variantServiceScenarios")
	@DisplayName("DDT - ProductVariantService Operations")
	void variantService_DDT(VariantServiceScenario scenario) {
		CreateVariantRequest request = new CreateVariantRequest("SKU-TEST-" + scenario.testId(),
				"1234567890" + scenario.testId().substring(2), scenario.price(), null, scenario.initialStock(), "Vermelho",
				"M");

		try {
			if (scenario.productExists()) {
				ProductEntity productEntity = ProductEntity.builder().id(existingProductId).title("Produto Teste")
						.price(new BigDecimal("100.00")).build();
				lenient().when(productRepository.findById(existingProductId)).thenReturn(Optional.of(productEntity));
			} else {
				lenient().when(productRepository.findById(existingProductId)).thenReturn(Optional.empty());
			}

			lenient().when(variantRepository.existsBySku(anyString())).thenReturn(scenario.skuExists());
			lenient().when(gtinGenerator.generateInternalEan13()).thenReturn("1234567890128");

			// Mock do SecurityValidator para simular as falhas de hardening
			if (scenario.testId().equals("VS11")) { // Path Traversal
				doThrow(new com.atelie.ecommerce.domain.exception.InvalidEntityException("Path Traversal detectado"))
						.when(securityValidator)
						.validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());
			} else if (scenario.testId().equals("VS12")) { // SQLi
				doThrow(new com.atelie.ecommerce.domain.exception.InvalidEntityException("SQL Injection detectado"))
						.when(securityValidator)
						.validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());
			}

			if (!scenario.shouldFail()) {
				ProductVariantEntity savedVariant = ProductVariantEntity.builder().id(UUID.randomUUID())
						.sku("SKU-TEST-" + scenario.testId())
						.price(scenario.price() != null ? scenario.price() : new BigDecimal("100.00"))
						.stock(scenario.initialStock() != null ? scenario.initialStock() : 0).build();

				lenient().when(variantRepository.save(any(ProductVariantEntity.class))).thenReturn(savedVariant);

				lenient().when(persistenceMapper.toDomainVariant(any(ProductVariantEntity.class))).thenReturn(
						ProductVariant.builder().id(savedVariant.getId()).sku(savedVariant.getSku()).build());
			}

			ProductVariant result = productVariantService.create(existingProductId, request);

			if (scenario.shouldFail()) {
				fail("Deveria ter falhado: " + scenario.description());
			}

			assertNotNull(result);
			verify(variantRepository, times(1)).save(any(ProductVariantEntity.class));

			if (scenario.addInventoryMovement()) {
				verify(inventoryService, times(1)).addMovement(any(UUID.class), eq(MovementType.IN), anyInt(),
						anyString(), eq("ProductVariantService"));
			} else {
				verify(inventoryService, never()).addMovement(any(), any(), anyInt(), any(), any());
			}

} catch (Exception e) {
if (!scenario.shouldFail()) {
fail("Não deveria ter falhado: " + scenario.description() + " -> " + e.getMessage());
}
if (scenario.expectedException() != null) {
assertTrue(scenario.expectedException().isInstance(e),
"Esperado: " + scenario.expectedException().getSimpleName() + ", obtido: " + e.getClass().getSimpleName());
}
if (scenario.expectedMessage() != null) {
assertTrue(e.getMessage().toLowerCase().contains(scenario.expectedMessage().toLowerCase()),
"Mensagem não contém '" + scenario.expectedMessage() + "': " + e.getMessage());
}
}
	}

	@DisplayName("[CF] VS14: Listar variantes por produto")
	@ParameterizedTest
	@MethodSource("variantServiceScenarios")
	void listByProduct_ValidRequest_ReturnsPagedVariants(VariantServiceScenario scenario) {
		Pageable pageable = PageRequest.of(0, 10);

		ProductVariantEntity variantEntity = ProductVariantEntity.builder().id(UUID.randomUUID()).sku("SKU-LIST-001")
				.price(new BigDecimal("150.00")).stock(10).build();

		Page<ProductVariantEntity> variantPage = new PageImpl<>(List.of(variantEntity), pageable, 1);

		when(variantRepository.findByProductId(existingProductId, pageable)).thenReturn(variantPage);

		when(persistenceMapper.toDomainVariantsPage(variantPage)).thenReturn(new PageImpl<>(
				List.of(ProductVariant.builder().id(variantEntity.getId()).sku(variantEntity.getSku()).build()),
				pageable, 1));

  Page<ProductVariant> result = productVariantService.listByProduct(existingProductId, pageable);

  assertNotNull(result);
  assertEquals(1, result.getTotalElements());
  verify(variantRepository, times(1)).findByProductId(existingProductId, pageable);
  }

  record UpdateVariantScenario(
      String testId,
      String description,
      boolean productExists,
      boolean variantExists,
      boolean skuDuplicate,
      boolean shouldFail,
      Class<? extends Exception> expectedException,
      String expectedMessage,
      UpdateVariantRequest request,
      boolean expectResetMainVariant) {
  }

  static Stream<UpdateVariantScenario> updateVariantScenarios() {
    return Stream.of(
        new UpdateVariantScenario("T01", "[CF] Update title only",
            true, true, false, false, null, null,
            new UpdateVariantRequest("New Title", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null),
            false),
        new UpdateVariantScenario("T02", "[CF] Update multiple fields",
            true, true, false, false, null, null,
            new UpdateVariantRequest("Updated Title", "Updated Desc", "SKU-NEW", "1234567890128",
                null, new BigDecimal("199.99"), 50, new BigDecimal("1.5"), new BigDecimal("10"),
                new BigDecimal("20"), new BigDecimal("30"), "Blue", "L", true, true, null),
            true),
        new UpdateVariantScenario("T03", "[FE] Product not found",
            false, true, false, true, NotFoundException.class, "Product not found",
            new UpdateVariantRequest("Title", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null),
            false),
        new UpdateVariantScenario("T04", "[FE] Variant not found",
            true, false, false, true, NotFoundException.class, "Variant not found",
            new UpdateVariantRequest("Title", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null),
            false),
        new UpdateVariantScenario("T05", "[FE] Duplicate SKU",
            true, true, true, true, ConflictException.class, "SKU already exists",
            new UpdateVariantRequest(null, null, "SKU-DUP", null, null, null, null, null, null, null, null, null, null, null, null, null),
            false),
        new UpdateVariantScenario("T06", "[CF] Set as main variant",
            true, true, false, false, null, null,
            new UpdateVariantRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null, true, null),
            true),
        new UpdateVariantScenario("T07", "[BC] Update with null fields — only non-null changed",
            true, true, false, false, null, null,
            new UpdateVariantRequest(null, null, null, null, null, new BigDecimal("299.99"), null, null, null, null, null, null, null, null, null, null),
            false));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("updateVariantScenarios")
  @DisplayName("DDT - ProductVariantService.update()")
  void update_DDT(UpdateVariantScenario scenario) {
    UUID productId = UUID.randomUUID();
    UUID variantId = UUID.randomUUID();

    if (scenario.productExists()) {
      ProductEntity productEntity = ProductEntity.builder().id(productId).title("Test Product")
          .price(new BigDecimal("100.00")).build();
      lenient().when(productRepository.findById(productId)).thenReturn(Optional.of(productEntity));
    } else {
      lenient().when(productRepository.findById(productId)).thenReturn(Optional.empty());
    }

    if (scenario.variantExists()) {
      ProductVariantEntity variantEntity = ProductVariantEntity.builder()
          .id(variantId)
          .sku("SKU-ORIGINAL")
          .title("Original Title")
          .description("Original Desc")
          .price(new BigDecimal("100.00"))
          .stock(10)
          .isMain(false)
          .build();
      lenient().when(variantRepository.findByIdWithLock(variantId)).thenReturn(Optional.of(variantEntity));
    } else {
      lenient().when(variantRepository.findByIdWithLock(variantId)).thenReturn(Optional.empty());
    }

    lenient().when(variantRepository.existsBySkuAndIdNot(anyString(), any(UUID.class)))
        .thenReturn(scenario.skuDuplicate());

    ProductVariantEntity savedVariant = ProductVariantEntity.builder()
        .id(variantId).sku("SKU-ORIGINAL").price(new BigDecimal("100.00")).stock(10).build();
    lenient().when(variantRepository.save(any(ProductVariantEntity.class))).thenReturn(savedVariant);

    lenient().when(persistenceMapper.toDomainVariant(any(ProductVariantEntity.class)))
        .thenReturn(ProductVariant.builder().id(variantId).sku("SKU-ORIGINAL").build());

    try {
      ProductVariant result = productVariantService.update(productId, variantId, scenario.request());

      if (scenario.shouldFail()) {
        fail("Should have thrown exception: " + scenario.description());
      }

      assertNotNull(result);
      verify(variantRepository, times(1)).save(any(ProductVariantEntity.class));

      if (scenario.expectResetMainVariant()) {
        verify(variantRepository, times(1)).resetMainVariant(productId);
      } else {
        verify(variantRepository, never()).resetMainVariant(any(UUID.class));
      }
    } catch (Exception e) {
      if (!scenario.shouldFail()) {
        fail("Should not have thrown exception: " + scenario.description() + " -> " + e.getMessage());
      }
      if (scenario.expectedException() != null) {
        assertTrue(scenario.expectedException().isInstance(e),
            "Expected: " + scenario.expectedException().getSimpleName()
                + ", got: " + e.getClass().getSimpleName());
      }
      if (scenario.expectedMessage() != null) {
        assertTrue(e.getMessage().toLowerCase().contains(scenario.expectedMessage().toLowerCase()),
            "Message does not contain '" + scenario.expectedMessage() + "': " + e.getMessage());
      }
    }
  }

  /**
   * Regressão: a coleção {@code media} é @OneToMany(orphanRemoval = true). Trocar
   * a instância gerenciada (variant.setMedia(novaInstancia)) faz o Hibernate
   * lançar "A collection with cascade=all-delete-orphan was no longer referenced
   * by the owning entity instance" no flush, derrubando o PATCH da variante com
   * 500. O sync deve MUTAR a coleção existente (clear()/addAll()), preservando a
   * identidade do PersistentSet. Este teste falha se alguém reintroduzir o
   * setMedia(novaInstancia).
   */
  @org.junit.jupiter.api.Test
  @DisplayName("update() reconcilia media in-place sem trocar a instância da coleção (orphanRemoval)")
  void update_ReconcilesMediaInPlace_PreservingCollectionInstance() {
    UUID productId = UUID.randomUUID();
    UUID variantId = UUID.randomUUID();

    ProductEntity productEntity = ProductEntity.builder().id(productId).title("Produto")
        .price(new BigDecimal("100.00")).build();
    when(productRepository.findById(productId)).thenReturn(Optional.of(productEntity));

    ProductMediaEntity existing = ProductMediaEntity.builder()
        .url("http://h/keep.jpg").type("IMAGE").isCover(true).sortOrder(0).build();
    ProductVariantEntity variantEntity = ProductVariantEntity.builder()
        .id(variantId).sku("SKU-1").title("Original").price(new BigDecimal("100.00")).stock(5)
        .isMain(false).media(new LinkedHashSet<>(List.of(existing))).build();
    variantEntity.setProduct(productEntity);
    when(variantRepository.findByIdWithLock(variantId)).thenReturn(Optional.of(variantEntity));
    when(variantRepository.save(any(ProductVariantEntity.class))).thenAnswer(inv -> inv.getArgument(0));
    when(persistenceMapper.toDomainVariant(any(ProductVariantEntity.class)))
        .thenReturn(ProductVariant.builder().id(variantId).sku("SKU-1").build());

    // Referência da instância gerenciada ANTES do update — não pode ser trocada.
    java.util.Set<ProductMediaEntity> managedBefore = variantEntity.getMedia();

    UpdateVariantRequest request = new UpdateVariantRequest(
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        List.of(
            new UpdateVariantRequest.MediaItem("http://h/keep.jpg", "IMAGE", true, 0),
            new UpdateVariantRequest.MediaItem("http://h/new.jpg", "IMAGE", false, 1)));

    productVariantService.update(productId, variantId, request);

    // Invariante central: mesma instância de coleção, apenas mutada.
    assertSame(managedBefore, variantEntity.getMedia(),
        "A coleção media deve ser mutada in-place, não substituída (orphanRemoval)");

    List<String> urls = variantEntity.getMedia().stream().map(ProductMediaEntity::getUrl).toList();
    assertEquals(List.of("http://h/keep.jpg", "http://h/new.jpg"), urls);
    assertTrue(variantEntity.getMedia().stream()
        .anyMatch(media -> "http://h/new.jpg".equals(media.getUrl())), "mídia nova deve ser adicionada");
  }

  /**
   * Regressão (bug 409 — idx_product_media_cover): substituir a imagem de capa
   * de uma variante remove a capa antiga e insere a nova na MESMA transação. O
   * índice único parcial do banco rejeitava o flush com SQLState 23505 (a INSERT
   * da nova capa rodava antes do DELETE da antiga, deixando duas linhas com
   * is_cover=true para o mesmo variant_id). O índice foi removido (migration V3)
   * e o invariante "uma só capa" passou a ser garantido AQUI, na API. Após a
   * troca deve restar exatamente UMA mídia com isCover=true (a nova url), a capa
   * antiga deve sumir da coleção e ser agendada para limpeza. Tem dente: se
   * alguém remover o guard coverAssigned do syncMedia, mais de uma capa
   * sobrevive e o teste quebra.
   */
  @org.junit.jupiter.api.Test
  @DisplayName("update() troca a capa mantendo exatamente uma cover (regressão idx_product_media_cover)")
  void update_ReplacesCover_KeepsExactlyOneCover() {
    UUID productId = UUID.randomUUID();
    UUID variantId = UUID.randomUUID();

    ProductEntity productEntity = ProductEntity.builder().id(productId).title("Produto")
        .price(new BigDecimal("100.00")).build();
    when(productRepository.findById(productId)).thenReturn(Optional.of(productEntity));

    ProductMediaEntity oldCover = ProductMediaEntity.builder()
        .url("http://h/old-cover.jpg").type("IMAGE").isCover(true).sortOrder(0).build();
    ProductVariantEntity variantEntity = ProductVariantEntity.builder()
        .id(variantId).sku("SKU-1").title("Original").price(new BigDecimal("100.00")).stock(5)
        .isMain(false).media(new LinkedHashSet<>(List.of(oldCover))).build();
    variantEntity.setProduct(productEntity);
    when(variantRepository.findByIdWithLock(variantId)).thenReturn(Optional.of(variantEntity));
    when(variantRepository.save(any(ProductVariantEntity.class))).thenAnswer(inv -> inv.getArgument(0));
    when(persistenceMapper.toDomainVariant(any(ProductVariantEntity.class)))
        .thenReturn(ProductVariant.builder().id(variantId).sku("SKU-1").build());

    // Substitui a capa: a antiga sai da lista; dois itens novos chegam marcados
    // como cover (simula payload com flag dupla). O guard coverAssigned deve
    // promover só o primeiro a capa — sem ele, sobrariam duas capas.
    UpdateVariantRequest request = new UpdateVariantRequest(
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        List.of(
            new UpdateVariantRequest.MediaItem("http://h/new-cover.jpg", "IMAGE", true, 0),
            new UpdateVariantRequest.MediaItem("http://h/extra.jpg", "IMAGE", true, 1)));

    productVariantService.update(productId, variantId, request);

    List<ProductMediaEntity> covers = variantEntity.getMedia().stream()
        .filter(media -> Boolean.TRUE.equals(media.getIsCover())).toList();
    assertEquals(1, covers.size(), "deve restar exatamente uma capa após a troca");
    assertEquals("http://h/new-cover.jpg", covers.get(0).getUrl(), "a capa deve ser a primeira nova url");
    assertTrue(variantEntity.getMedia().stream()
        .noneMatch(media -> "http://h/old-cover.jpg".equals(media.getUrl())),
        "a capa antiga deve ter sido removida da coleção");
    verify(mediaCleanupRegistrar)
        .scheduleCleanup(argThat(urls -> urls.contains("http://h/old-cover.jpg")));
  }

	/**
	 * Record representing a single delete scenario for data-driven testing.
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
				new DeleteScenario("D01", "[CF] Happy path - delete variant, returns void",
						true, true, true, 3, false, true,
						null, false, true),
				new DeleteScenario("D02", "[FE] Product not found - NotFoundException",
						false, true, true, 1, false, false,
						NotFoundException.class, false, false),
				new DeleteScenario("D03", "[FE] Variant not found - NotFoundException",
						true, false, true, 1, false, false,
						NotFoundException.class, false, false),
				new DeleteScenario("D04", "[FE] Deleting the only variant - ConflictException",
						true, true, true, 1, true, false,
						ConflictException.class, false, false),
				new DeleteScenario("D05", "[CF] Deleting main variant with others - auto-promotes",
						true, true, true, 3, true, true,
						null, true, true),
				new DeleteScenario("D06", "[CF] Deleting non-main variant - no auto-promotion",
						true, true, true, 3, false, true,
						null, false, true),
				new DeleteScenario("D07", "[CF] Media cleanup scheduled for variant media URLs",
						true, true, true, 2, false, true,
						null, false, true));
	}

	/**
	 * Executes each delete scenario, verifying expected behavior including
	 * exception types, resetMainVariant calls, media cleanup scheduling,
	 * and variant deletion.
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
			assertThrows(scenario.expectedException(),
					() -> productVariantService.delete(productId, variantId));
			return;
		}

		productVariantService.delete(productId, variantId);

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

	/** Builds a list of variant entities for the given scenario. */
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
