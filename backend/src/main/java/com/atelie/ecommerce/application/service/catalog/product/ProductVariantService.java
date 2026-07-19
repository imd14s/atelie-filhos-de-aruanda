package com.atelie.ecommerce.application.service.catalog.product;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.catalog.product.CreateVariantRequest;
import com.atelie.ecommerce.application.dto.catalog.product.UpdateVariantRequest;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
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

/**
 * Service para gestão de variantes de produtos. Responsável pela criação,
 * listagem e regras de negócio específicas de variantes (SKU, GTIN, Estoque).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProductVariantService {

	private final JpaProductRepository productRepository;
	private final JpaProductVariantRepository variantRepository;
	private final GtinGeneratorService gtinGenerator;
	private final ProductPersistenceMapper persistenceMapper;
	private final SecurityValidator securityValidator;
	private final MediaCleanupRegistrar mediaCleanupRegistrar;
	private final VariantSlugGenerator slugGenerator;

	/**
	 * Cria uma nova variante para um produto existente. Gera SKU e GTIN
	 * automaticamente se não fornecidos.
	 *
	 * @param productId
	 *            ID do produto pai.
	 * @param request
	 *            Dados da nova variante.
	 * @return Modelo de domínio da variante criada.
	 */
	@Transactional
	public ProductVariant create(UUID productId, CreateVariantRequest request) {
		// Validações de segurança (Hardening)
		securityValidator.validateField("Variant SKU", request.sku(), true, true, true);
		securityValidator.validateField("Variant GTIN", request.gtin(), false, true, false);
		securityValidator.validateField("Variant Color", request.color(), true, true, false);
		securityValidator.validateField("Variant Size", request.size(), true, true, false);

		ProductEntity product = productRepository.findById(productId)
				.orElseThrow(() -> new NotFoundException("Produto pai não encontrado"));

		String variantSku = (request.sku() == null || request.sku().isBlank())
				? "SKU-" + product.getId().toString().substring(0, 8).toUpperCase() + "-"
						+ UUID.randomUUID().toString().substring(0, 4)
				: request.sku();

		if (variantRepository.existsBySku(variantSku)) {
			if (request.sku() != null && !request.sku().isBlank()) {
				throw new ConflictException("SKU já existe: " + variantSku);
			}
			variantSku = "SKU-" + product.getId().toString().substring(0, 8).toUpperCase() + "-"
					+ UUID.randomUUID().toString().substring(0, 4);
		}

		String gtin = (request.gtin() == null || request.gtin().isBlank())
				? gtinGenerator.generateInternalEan13()
				: request.gtin();

		Integer stock = request.initialStock() != null ? request.initialStock() : 0;

		BigDecimal price = request.price() != null && request.price().compareTo(BigDecimal.ZERO) > 0
				? request.price()
				: BigDecimal.ZERO;

		ProductVariantEntity variant = ProductVariantEntity.builder()
				.product(product)
				.sku(variantSku)
				.gtin(gtin)
				.price(price)
				.originalPrice(request.originalPrice())
				.stock(stock)
				.color(request.color())
				.size(request.size())
				.title(request.title())
				.description(request.description())
				.weight(request.weight())
				.height(request.height())
				.width(request.width())
				.length(request.length())
				.active(true)
				.build();
		variant.setSlug(slugGenerator.generate(variant.getTitle(), request.color(), request.size(), null, null));

		ProductVariantEntity saved = variantRepository.save(variant);

		// Sincroniza mídia se fornecida na criação
		if (request.media() != null && !request.media().isEmpty()) {
			List<UpdateVariantRequest.MediaItem> updateMedia = request.media().stream()
					.map(item -> new UpdateVariantRequest.MediaItem(item.url(), item.type(), item.isCover(), item.sortOrder()))
					.toList();
			syncMedia(saved, updateMedia);
			variantRepository.save(saved);
		}

		return persistenceMapper.toDomainVariant(saved);
	}

	/**
	 * Lista todas as variantes vinculadas a um produto.
	 *
	 * @param productId
	 *            ID do produto.
	 * @param pageable
	 *            Informação de paginação.
	 * @return Página de modelos de domínio das variantes.
	 */
	@Transactional(readOnly = true)
	public Page<ProductVariant> listByProduct(UUID productId, Pageable pageable) {
		return persistenceMapper.toDomainVariantsPage(variantRepository.findByProductId(productId, pageable));
	}

  /**
   * Partially updates an existing product variant. Only non-null fields
   * from the request are applied (PATCH semantics). Validates SKU uniqueness
   * and resets main variant flag when setting a new main variant.
   *
   * @param productId  ID of the parent product (used for lookup and main-variant reset).
   * @param variantId  ID of the variant to update.
   * @param request    DTO containing the fields to update (nullable entries are skipped).
   * @return Domain model of the updated variant.
   * @throws NotFoundException  if the product or variant does not exist.
   * @throws ConflictException  if the requested SKU is already in use by another variant.
   */
  @Transactional
  public ProductVariant update(UUID productId, UUID variantId, UpdateVariantRequest request) {
    ProductEntity product = productRepository.findById(productId)
        .orElseThrow(() -> new NotFoundException("Product not found"));

    ProductVariantEntity variant = variantRepository.findByIdWithLock(variantId)
        .orElseThrow(() -> new NotFoundException("Variant not found"));

    if (request.sku() != null) {
      securityValidator.validateField("Variant SKU", request.sku(), true, true, true);
      if (variantRepository.existsBySkuAndIdNot(request.sku(), variantId)) {
        throw new ConflictException("SKU already exists: " + request.sku());
      }
      variant.setSku(request.sku());
    }

    if (request.gtin() != null) {
      securityValidator.validateField("Variant GTIN", request.gtin(), false, true, false);
      variant.setGtin(request.gtin());
    }

    if (Boolean.TRUE.equals(request.isMain())) {
      variantRepository.resetMainVariant(productId);
      variant.setIsMain(true);
      product.setParentVariantId(variantId);
    }

    if (request.title() != null) {
      variant.setTitle(request.title());
    }
    if (request.description() != null) {
      variant.setDescription(request.description());
    }
    if (request.price() != null) {
      variant.setPrice(request.price());
    }
    if (request.originalPrice() != null) {
      variant.setOriginalPrice(request.originalPrice());
    }
    if (request.stock() != null) {
      variant.setStock(request.stock());
    }
    if (request.weight() != null) {
      variant.setWeight(request.weight());
    }
    if (request.height() != null) {
      variant.setHeight(request.height());
    }
    if (request.width() != null) {
      variant.setWidth(request.width());
    }
    if (request.length() != null) {
      variant.setLength(request.length());
    }
    if (request.color() != null) {
      variant.setColor(request.color());
    }
    if (request.size() != null) {
      variant.setSize(request.size());
    }
    if (request.active() != null) {
      variant.setActive(request.active());
    }
    if (request.isMain() != null && !Boolean.TRUE.equals(request.isMain())) {
      variant.setIsMain(request.isMain());
    }

    if (request.media() != null) {
      syncMedia(variant, request.media());
    }

    // Regenera o slug a partir de título/cor/tamanho atuais (estável quando nada
    // muda; a checagem de unicidade ignora a própria variante).
    variant.setSlug(slugGenerator.generate(variant.getTitle(), variant.getColor(), variant.getSize(), variantId, null));

    ProductVariantEntity saved = variantRepository.save(variant);
    return persistenceMapper.toDomainVariant(saved);
  }

  /**
   * Reconciles the variant's media list against the requested one. Existing
   * entries are matched by url so the persisted IDs survive across edits.
   * Missing urls are removed; new urls are appended; isCover and sortOrder
   * are applied from the request. Cleanup of removed media URLs is scheduled
   * via MediaCleanupRegistrar.
   *
   * @param variant       the variant whose media collection will be reconciled
   * @param requestedItems the desired end-state list (already validated for
   *                       at-most-one cover by the caller, but this method
   *                       also enforces the invariant defensively)
   */
  private void syncMedia(ProductVariantEntity variant, List<UpdateVariantRequest.MediaItem> requestedItems) {
    LinkedHashSet<ProductMediaEntity> current = variant.getMedia() != null
        ? new LinkedHashSet<>(variant.getMedia())
        : new LinkedHashSet<>();
    Map<String, ProductMediaEntity> byUrl = new HashMap<>();
    for (ProductMediaEntity entry : current) {
      if (entry.getUrl() != null) {
        byUrl.put(entry.getUrl(), entry);
      }
    }

    LinkedHashSet<String> keptUrls = new LinkedHashSet<>();
    LinkedHashSet<ProductMediaEntity> nextMedia = new LinkedHashSet<>();
    boolean coverAssigned = false;
    int order = 0;

    for (UpdateVariantRequest.MediaItem item : requestedItems) {
      if (item == null || item.url() == null || item.url().isBlank()) {
        continue;
      }
      keptUrls.add(item.url());
      ProductMediaEntity media = byUrl.get(item.url());
      if (media == null) {
        media = ProductMediaEntity.builder()
            .url(item.url())
            .type(item.type() != null ? item.type() : "IMAGE")
            .isCover(false)
            .sortOrder(order)
            .build();
        media.setVariant(variant);
        media.setProduct(variant.getProduct());
      } else {
        if (item.type() != null) {
          media.setType(item.type());
        }
        media.setSortOrder(item.sortOrder() != null ? item.sortOrder() : order);
      }
      boolean wantsCover = Boolean.TRUE.equals(item.isCover()) && !coverAssigned
          && !"VIDEO".equalsIgnoreCase(media.getType());
      media.setIsCover(wantsCover);
      if (wantsCover) {
        coverAssigned = true;
      }
      nextMedia.add(media);
      order++;
    }

    List<String> orphanUrls = current.stream()
        .filter(entry -> entry.getUrl() != null && !keptUrls.contains(entry.getUrl()))
        .map(ProductMediaEntity::getUrl)
        .toList();

    // A coleção `media` é @OneToMany(orphanRemoval = true): o Hibernate proíbe
    // substituir a instância gerenciada (variant.setMedia(novo)) — isso dispara
    // "A collection with cascade=all-delete-orphan was no longer referenced...".
    // Mutamos a coleção existente in-place: clear() remove os órfãos (delete em
    // cascata) e addAll() insere os mantidos/novos, preservando a identidade do
    // PersistentSet rastreado pela sessão.
    Set<ProductMediaEntity> managed = variant.getMedia();
    if (managed == null) {
      variant.setMedia(nextMedia);
    } else {
      managed.clear();
      managed.addAll(nextMedia);
    }

    if (!orphanUrls.isEmpty()) {
      mediaCleanupRegistrar.scheduleCleanup(orphanUrls);
    }
  }

  /**
  * Busca e filtra variantes globalmente (para uso no catálogo).
  *
  * @param query
  * Termo de busca (nome ou SKU).
  * @param categoryId
  * ID da categoria.
  * @param stockFilter
  * Filtro de estoque.
  * @param pageable
  * Paginação.
  * @return Página de variantes filtradas.
  */
	@Transactional(readOnly = true)
	public Page<ProductVariant> searchAndFilterVariants(String query, UUID categoryId, String stockFilter,
			Pageable pageable) {
		return persistenceMapper.toDomainVariantsPage(variantRepository.findAll(
				com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantSpecification
						.filterVariants(query, categoryId, stockFilter),
				pageable));
	}

	/**
	 * Deletes a product variant by its ID. Enforces business rules:
	 * - Product must exist
	 * - Variant must exist and belong to the product
	 * - Product must retain at least one variant
	 * - If the deleted variant is the main variant, auto-promotes another variant
	 * - Schedules cleanup of variant media URLs
	 *
	 * @param productId the ID of the parent product; must not be null
	 * @param variantId the ID of the variant to delete; must not be null
	 * @throws NotFoundException if the product or variant is not found
	 * @throws ConflictException if the variant is the only one for the product
	 */
	@SuppressWarnings("PMD.UnusedLocalVariable")
	@Transactional
	public void delete(UUID productId, UUID variantId) {
		log.warn("[DELETE Variant] STEP 1: Entered service.delete — productId={}, variantId={}", productId, variantId);

		ProductEntity product = productRepository.findById(productId)
				.orElseThrow(() -> new NotFoundException("Produto não encontrado"));
		log.warn("[DELETE Variant] STEP 2: Product found — productId={}, hasParentVariantId={}",
				product.getId(), product.getParentVariantId() != null);

		ProductVariantEntity variantEntity = variantRepository.findById(variantId)
				.orElseThrow(() -> new NotFoundException("Variante não encontrada"));
		log.warn("[DELETE Variant] STEP 3: Variant found — variantId={}, isMain={}, sku={}",
				variantEntity.getId(), variantEntity.getIsMain(), variantEntity.getSku());

		if (!variantEntity.getProduct().getId().equals(productId)) {
			log.warn("[DELETE Variant] FAIL: variant {} does not belong to product {}", variantId, productId);
			throw new NotFoundException("Variante não encontrada");
		}

		List<ProductVariantEntity> productVariants = variantRepository.findByProductId(productId);
		log.warn("[DELETE Variant] STEP 4: Product has {} variant(s)", productVariants.size());

		if (productVariants.size() <= 1) {
			log.warn("[DELETE Variant] FAIL: product {} has only 1 variant — cannot delete", productId);
			throw new ConflictException("Produto deve ter ao menos 1 variante");
		}

		if (Boolean.TRUE.equals(variantEntity.getIsMain())) {
			log.warn("[DELETE Variant] STEP 5: Variant is MAIN — resetting and promoting next");
			variantRepository.resetMainVariant(productId);
			productVariants.stream()
					.filter(remaining -> !remaining.getId().equals(variantId))
					.findFirst()
					.ifPresent(nextMain -> {
						nextMain.setIsMain(true);
						product.setParentVariantId(nextMain.getId());
						log.warn("[DELETE Variant] STEP 5b: Promoted variant {} as new main", nextMain.getId());
					});
		} else {
			log.warn("[DELETE Variant] STEP 5: Variant is NOT main — skipping promotion");
		}

		List<String> mediaUrls = variantEntity.getMedia().stream()
				.map(ProductMediaEntity::getUrl)
				.toList();
		log.warn("[DELETE Variant] STEP 6: Collected {} media URL(s) for cleanup", mediaUrls.size());

		variantRepository.delete(variantEntity);
		log.warn("[DELETE Variant] STEP 7: variantRepository.delete() called — scheduling SQL DELETE");
		// Forces immediate execution of the scheduled SQL DELETE. Without this
		// flush the EntityManager may not flush before the transaction commits
		// (FlushMode.AUTO edge cases), making the endpoint return 204 while the
		// row stays in the database.
		variantRepository.flush();
		log.warn("[DELETE Variant] STEP 8: variantRepository.flush() executed — SQL DELETE should now be sent to DB");

		mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
		log.warn("[DELETE Variant] STEP 9: Scheduled cleanup of {} media URL(s) — method returning", mediaUrls.size());
	}
}
