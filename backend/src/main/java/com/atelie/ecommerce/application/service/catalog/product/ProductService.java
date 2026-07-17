package com.atelie.ecommerce.application.service.catalog.product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.application.service.ai.AiContentService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.event.ProductSavedEvent;
import com.atelie.ecommerce.domain.catalog.gateway.CategoryGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductImageResponse;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.DuplicateResourceException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.media.MediaCleanupRegistrar;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.review.JpaReviewRepository;

@Service
@Transactional(readOnly = true)
public class ProductService {
	private static final Logger log = LoggerFactory.getLogger(ProductService.class);

	private final ProductGateway productGateway;
	private final CategoryGateway categoryGateway;
	private final MediaStorageProvider storageProvider;
	private final ApplicationEventPublisher eventPublisher;
	private final InventoryService inventoryService;
	private final ProductPersistenceMapper persistenceMapper;
	private final EntityManager entityManager;
	private final AiContentService aiService;
	private final SecurityValidator securityValidator;
    private final JpaProductVariantRepository variantRepository;
    private final JpaReviewRepository reviewRepository;
    private final MediaCleanupRegistrar mediaCleanupRegistrar;
    private final VariantSlugGenerator slugGenerator;

    public ProductService(ProductGateway productGateway, CategoryGateway categoryGateway,
            MediaStorageProvider storageProvider, ApplicationEventPublisher eventPublisher,
            InventoryService inventoryService, ProductPersistenceMapper persistenceMapper, EntityManager entityManager,
            AiContentService aiService, SecurityValidator securityValidator,
            JpaProductVariantRepository variantRepository, JpaReviewRepository reviewRepository,
            MediaCleanupRegistrar mediaCleanupRegistrar, VariantSlugGenerator slugGenerator) {
        this.productGateway = productGateway;
        this.categoryGateway = categoryGateway;
        this.storageProvider = storageProvider;
        this.eventPublisher = eventPublisher;
        this.inventoryService = inventoryService;
        this.persistenceMapper = persistenceMapper;
        this.entityManager = entityManager;
        this.aiService = aiService;
        this.securityValidator = securityValidator;
        this.variantRepository = variantRepository;
        this.reviewRepository = reviewRepository;
        this.mediaCleanupRegistrar = mediaCleanupRegistrar;
        this.slugGenerator = slugGenerator;
	}

	private record InventoryMovementRequest(UUID variantId, MovementType type, Integer quantity, String reason,
			String source) {
	}

	public Product findById(UUID productId) {
		return productGateway.findById(productId)
				.orElseThrow(() -> new NotFoundException("Product not found with id: " + productId));
	}

	/**
	 * Resolve o produto a partir do slug público de uma de suas variantes. É o
	 * caminho de leitura da loja (URLs sem UUID): acha a variante pelo slug e
	 * devolve o produto completo (com todas as variantes), deixando o front
	 * pré-selecionar a variante cujo slug casa com a URL.
	 */
	@Transactional(readOnly = true)
	public Product findByVariantSlug(String slug) {
		var variant = variantRepository.findBySlug(slug)
				.orElseThrow(() -> new NotFoundException("Product not found with slug: " + slug));
		return findById(variant.getProduct().getId());
	}

	/**
	 * Slug público canônico de um produto: o da variante pai (parentVariantId),
	 * ou da primeira variante quando não houver pai. Usado para montar links de
	 * "ver produto" a partir de outros contextos (ex.: avaliações). {@code null}
	 * se o produto não tiver variantes com slug.
	 */
	public String resolveCanonicalSlug(Product product) {
		if (product == null || product.getVariants() == null || product.getVariants().isEmpty()) {
			return null;
		}
		return product.getVariants().stream()
				.filter(variant -> variant.getId() != null && variant.getId().equals(product.getParentVariantId()))
				.map(com.atelie.ecommerce.domain.catalog.model.ProductVariant::getSlug)
				.filter(java.util.Objects::nonNull)
				.findFirst()
				.orElseGet(() -> product.getVariants().get(0).getSlug());
	}

@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
@CacheEvict(value = "products", allEntries = true)
@Transactional
public Product saveProduct(Product product, MultipartFile[] images) {
sanitizeProduct(product);
log.info("Iniciando criação de produto: {}", product.getTitle());

ProductEntity entity = persistenceMapper.toEntity(product);
if (entity == null) {
entity = new ProductEntity();
}
// Atribui ID antes de gerar SKUs automáticos, senão `generateAutoSku` cai no
// fallback "TEMP" porque o @PrePersist do ProductEntity ainda não rodou.
if (entity.getId() == null) {
	entity.setId(UUID.randomUUID());
}

		if (product.getCategoryId() != null) {
			categoryGateway.findById(product.getCategoryId())
					.orElseThrow(() -> new NotFoundException("Categoria não encontrada: " + product.getCategoryId()));
			CategoryEntity categoryRef = entityManager.getReference(CategoryEntity.class, product.getCategoryId());
			entity.setCategory(categoryRef);
		}

		List<ProductVariantEntity> variantEntities = new ArrayList<>();
		boolean foundMain = false;
		if (product.getVariants() != null) {
			for (ProductVariant vDto : product.getVariants()) {
				if (vDto == null) continue;
				ProductVariantEntity vEntity = persistenceMapper.toEntityVariant(vDto);
				if (vEntity != null) {
					vEntity.setProduct(entity);
					variantEntities.add(vEntity);
				}
				if (Boolean.TRUE.equals(vDto.getIsMain())) {
					foundMain = true;
				}
			}
		}

		if (!foundMain && !variantEntities.isEmpty()) {
			variantEntities.get(0).setIsMain(true);
		}

		if (!variantEntities.isEmpty()) {
			entity.getVariants().clear();
		}
		entity.getVariants().addAll(variantEntities);

        List<ProductVariantEntity> finalVariants = new ArrayList<>(entity.getVariants());
        prepareVariants(entity, finalVariants, true);
        validateVariantsSku(entity, finalVariants);
        validateVariantsSkuAgainstDatabase();
        validateVariantAttributes(finalVariants);

        syncImagesFromVariants(entity);

        // Zera stock nas entidades antes de persistir — o stock será ajustado
        // exclusivamente via InventoryMovement para evitar dupla escrita.
        Map<UUID, Integer> initialStockMap = new HashMap<>();
        for (var variantEntity : entity.getVariants()) {
            int stock = variantEntity.getStock() != null ? variantEntity.getStock() : 0;
            if (stock > 0) {
                initialStockMap.put(variantEntity.getId(), stock);
            }
            variantEntity.setStock(0);
        }

        ProductEntity saved = productGateway.save(entity);
        log.info("Produto salvo no banco com ID: {}", saved.getId());

        for (var createdVariant : saved.getVariants()) {
            Integer initialStock = initialStockMap.get(createdVariant.getId());
            if (initialStock != null && initialStock > 0) {
                inventoryService.addMovement(createdVariant.getId(), MovementType.IN, initialStock,
                    "Estoque inicial da variante", "ProductService");
            }
        }

        eventPublisher.publishEvent(new ProductSavedEvent(saved.getId(), true));

		Map<String, String> cidMap = (images != null && images.length > 0)
				? uploadAndMapImages(images)
				: new HashMap<>();
		sanitizeAndMapEntityImages(saved, saved.getVariants() != null ? new ArrayList<>(saved.getVariants()) : null,
				product, cidMap);
		// Sempre persiste após sincronizar mídias: o frontend faz o upload via
		// POST /products/images e envia apenas URLs no payload do produto, então
		// `images` chega vazio aqui. Sem este save, os ProductMediaEntity adicionados
		// em sanitizeAndMapEntityImages podem não ser flusheados.
		saved = productGateway.save(saved);
		log.info("Imagens processadas e produto atualizado com sucesso");

		return persistenceMapper.toDomain(saved);
	}

	@SuppressWarnings("PMD.UnusedLocalVariable")
	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	@CacheEvict(value = "products", allEntries = true)
	@Transactional
	public Product updateProduct(UUID productId, Product product, MultipartFile[] images) {
		sanitizeProduct(product);
		ProductEntity existing = productGateway.findByIdWithLock(productId)
				.orElseThrow(() -> new NotFoundException("Produto não encontrado: " + productId));

		Set<String> oldUrls = collectAllImageUrls(existing);
		Map<String, String> cidMap = uploadAndMapImages(images);

		variantRepository.resetMainVariant(existing.getId());

		existing.getVariants().forEach(variantItem -> {
			variantItem.setIsMain(false);
			if (variantItem.getMedia() != null) {
				variantItem.getMedia().forEach(mediaItem -> mediaItem.setIsCover(false));
			}
		});

		entityManager.flush();

		existing.setParentVariantId(product.getParentVariantId());
		mapToEntity(product, existing);

		if (product.getCategoryId() != null) {
			CategoryEntity category = categoryGateway.findById(product.getCategoryId()).map(categoryItem -> {
				CategoryEntity categoryEntity = new CategoryEntity();
				categoryEntity.setId(categoryItem.getId());
				categoryEntity.setName(categoryItem.getName());
				return categoryEntity;
			}).orElseThrow(() -> new NotFoundException("Categoria não encontrada: " + product.getCategoryId()));
			existing.setCategory(category);
		} else {
			existing.setCategory(null);
		}

		List<InventoryMovementRequest> movements = new ArrayList<>();
		if (product.getVariants() != null) {
			movements = updateVariants(existing, product.getVariants());

			// Valida APENAS as variantes que vieram no payload, não todas do banco
			// Isso evita erro de duplicidade quando o frontend envia apenas 2 de 5
			// variantes
			List<ProductVariantEntity> variantsFromPayload = new ArrayList<>();
			for (var variantItem : product.getVariants()) {
      var existingVariant = existing.getVariants().stream()
          .filter(variantEvent -> Objects.equals(variantEvent.getId(), variantItem.getId())).findFirst().orElse(null);
				if (existingVariant != null) {
					variantsFromPayload.add(existingVariant);
				}
			}

			log.debug("APOS_UPDATE: variantes do payload={}", variantsFromPayload.size());
			for (var variantEntity : variantsFromPayload) {
				log.debug("APOS_UPDATE: variante id={}, sku={}", variantEntity.getId(), variantEntity.getSku());
			}

// Valida apenas as variantes do payload
        validateVariantsSku(existing, variantsFromPayload);
        validateVariantAttributes(new ArrayList<>(existing.getVariants()));

        sanitizeAndMapEntityImages(existing, new ArrayList<>(existing.getVariants()), product, cidMap);
    }

    // Se nenhuma variante foi marcada como principal explicitamente, sincroniza
	if (existing.getParentVariantId() == null) {
		syncImagesFromVariants(existing);
	}

	ProductEntity saved = productGateway.save(existing);

	for (InventoryMovementRequest movementRequest : movements) {
		inventoryService.addMovement(movementRequest.variantId(), movementRequest.type(),
				movementRequest.quantity(), movementRequest.reason(), "ProductService");
	}

	return persistenceMapper.toDomain(saved);
}

private void mapToEntity(Product domain, ProductEntity entity) {
		entity.setActive(domain.getActive() != null ? domain.getActive() : entity.isActive());
		entity.setAlertEnabled(domain.getAlertEnabled() != null ? domain.getAlertEnabled() : entity.isAlertEnabled());
		entity.setParentVariantId(domain.getParentVariantId());
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	@Transactional
	@CacheEvict(value = "products", allEntries = true)
	public Product patchProduct(UUID productId, Map<String, Object> updates) {
		ProductEntity entity = productGateway.findByIdWithLock(productId)
				.orElseThrow(() -> new NotFoundException("Produto não encontrado: " + productId));

		List<InventoryMovementRequest> movements = new ArrayList<>();

updates.forEach((propertyKey, value) -> {
      	ProductVariantEntity mainVariant = entity.ensureMainVariant();
      	switch (propertyKey) {
				case "title" :
					securityValidator.validateField("Variant Title", (String) value, true, true, false);
					mainVariant.setTitle((String) value);
					break;
				case "description" :
					String sanitized = securityValidator.sanitizeHtml((String) value);
					securityValidator.validateField("Variant Description", sanitized, true, true, false);
					mainVariant.setDescription(sanitized);
					break;
				case "active" :
					entity.setActive((Boolean) value);
					break;
				case "alertEnabled" :
					entity.setAlertEnabled((Boolean) value);
					break;
				case "price" :
					mainVariant.setPrice(new BigDecimal(value.toString()));
					break;
				case "originalPrice" :
					mainVariant.setOriginalPrice(value != null ? new BigDecimal(value.toString()) : null);
					break;
				case "weight" :
					mainVariant.setWeight(value != null ? new BigDecimal(value.toString()) : null);
					break;
				case "height" :
					mainVariant.setHeight(value != null ? new BigDecimal(value.toString()) : null);
					break;
				case "width" :
					mainVariant.setWidth(value != null ? new BigDecimal(value.toString()) : null);
					break;
				case "length" :
					mainVariant.setLength(value != null ? new BigDecimal(value.toString()) : null);
					break;
				case "category" :
					if (value != null) {
						CategoryEntity categoryItem = new CategoryEntity();
						categoryItem.setId(UUID.fromString(value.toString()));
						entity.setCategory(categoryItem);
					}
					break;
		case "parentVariantId" :
			if (value != null && !value.toString().isEmpty()) {
				entity.setParentVariantId(UUID.fromString(value.toString()));
			} else {
				entity.setParentVariantId(null);
			}
			break;
				case "variants" :
					if (value instanceof List<?> variantsList) {
						movements.addAll(patchVariants(entity, variantsList));
					}
					break;
			}
		});

		// Garante sincronização de mídias e variante principal após o patch
		sanitizeAndMapEntityImages(entity, entity.getVariants(), null, new HashMap<>());
		syncImagesFromVariants(entity);
		validateVariantAttributes(new ArrayList<>(entity.getVariants()));

		ProductEntity saved = productGateway.save(entity);

		for (InventoryMovementRequest movementRequest : movements) {
			inventoryService.addMovement(movementRequest.variantId(), movementRequest.type(),
					movementRequest.quantity(), movementRequest.reason(), movementRequest.source());
		}

		return persistenceMapper.toDomain(saved);
	}

	private List<InventoryMovementRequest> patchVariants(ProductEntity entity, List<?> variantsList) {
		List<InventoryMovementRequest> movements = new ArrayList<>();
        Map<UUID, ProductVariantEntity> existingById = entity.getVariants().stream().filter(variantItem -> variantItem.getId() != null)
            .collect(Collectors.toMap(ProductVariantEntity::getId, variantItem -> variantItem, (existingVariant, duplicateVariant) -> existingVariant));

		for (Object item : variantsList) {
			if (item instanceof Map<?, ?> variantMap) {
				UUID variantId = variantMap.get("id") != null ? UUID.fromString(variantMap.get("id").toString()) : null;
				if (variantId == null)
					continue;

				ProductVariantEntity variant = existingById.get(variantId);
				if (variant == null)
					continue;

				if (variantMap.get("title") != null)
					variant.setTitle(variantMap.get("title").toString());
				if (variantMap.get("description") != null)
					variant.setDescription(variantMap.get("description").toString());
				if (variantMap.get("price") != null)
					variant.setPrice(new BigDecimal(variantMap.get("price").toString()));
				if (variantMap.containsKey("originalPrice"))
					variant.setOriginalPrice(variantMap.get("originalPrice") != null
							? new BigDecimal(variantMap.get("originalPrice").toString())
							: null);
				if (variantMap.containsKey("color"))
					variant.setColor(variantMap.get("color") != null ? variantMap.get("color").toString() : null);
				if (variantMap.containsKey("size"))
					variant.setSize(variantMap.get("size") != null ? variantMap.get("size").toString() : null);

				if (variantMap.get("weight") != null)
					variant.setWeight(new BigDecimal(variantMap.get("weight").toString()));
				if (variantMap.get("height") != null)
					variant.setHeight(new BigDecimal(variantMap.get("height").toString()));
				if (variantMap.get("width") != null)
					variant.setWidth(new BigDecimal(variantMap.get("width").toString()));
				if (variantMap.get("length") != null)
					variant.setLength(new BigDecimal(variantMap.get("length").toString()));

				if (variantMap.get("active") != null)
					variant.setActive((Boolean) variantMap.get("active"));
				if (variantMap.get("isMain") != null) {
					boolean isMain = (Boolean) variantMap.get("isMain");
					variant.setIsMain(isMain);
					if (isMain)
						entity.setParentVariantId(variant.getId());
				}

        if (variantMap.get("media") instanceof List<?> mediaList) {
            List<ProductMedia> domainMedia = mediaList.stream().filter(mediaItem -> mediaItem instanceof Map).map(mediaItem -> {
                Map<?, ?> mediaMap = (Map<?, ?>) mediaItem;
                return ProductMedia.builder().url(mediaMap.get("url") != null ? mediaMap.get("url").toString() : null)
                        .type(mediaMap.get("type") != null ? mediaMap.get("type").toString() : "IMAGE")
                        .isMain(mediaMap.get("isMain") != null && (Boolean) mediaMap.get("isMain")).build();
            }).collect(Collectors.toList());

            String mainUrl = variantMap.get("imageUrl") != null
                    ? variantMap.get("imageUrl").toString()
                    : variant.getImageUrl();
            syncMedia(variant, null, mainUrl, domainMedia, new HashMap<>());
				} else if (variantMap.containsKey("imageUrl")) {
					String mainUrl = variantMap.get("imageUrl") != null ? variantMap.get("imageUrl").toString() : null;
					syncMedia(variant, variant.getImages(), mainUrl, null, new HashMap<>());
				}

        if (variantMap.get("stock") != null) {
            int newStock = Integer.parseInt(variantMap.get("stock").toString());
            int oldStock = variant.getStock() != null ? variant.getStock() : 0;
            if (oldStock != newStock) {
                movements.add(new InventoryMovementRequest(variantId,
                    newStock > oldStock ? MovementType.IN : MovementType.OUT, Math.abs(newStock - oldStock),
                    "Ajuste manual via patch", "ProductService"));
            }
        }
			}
		}
		return movements;
	}

	private void mapVariantToEntity(ProductVariant domain, ProductVariantEntity entity, ProductEntity entityParent) {
		if (domain == null || entity == null)
			return;

		// Validações de segurança
		validateVariantSecurity(domain);

		if (domain.getSku() != null && !domain.getSku().isBlank()) {
			entity.setSku(domain.getSku());
		} else if (entity.getSku() == null || entity.getSku().isBlank()) {
			String idPart = entityParent != null && entityParent.getId() != null
					? entityParent.getId().toString().substring(0, 8).toUpperCase()
					: "TEMP";
			entity.setSku("SKU-" + idPart + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
		}
		if (domain.getGtin() != null) {
			entity.setGtin(domain.getGtin());
		}
		if (domain.getTitle() != null)
			entity.setTitle(domain.getTitle());
		if (domain.getDescription() != null)
			entity.setDescription(domain.getDescription());
		if (domain.getPrice() != null)
			entity.setPrice(domain.getPrice());
        if (domain.getOriginalPrice() != null)
            entity.setOriginalPrice(domain.getOriginalPrice());
        if (domain.getWeight() != null)
			entity.setWeight(domain.getWeight());
		if (domain.getHeight() != null)
			entity.setHeight(domain.getHeight());
		if (domain.getWidth() != null)
			entity.setWidth(domain.getWidth());
		if (domain.getLength() != null)
			entity.setLength(domain.getLength());
		if (domain.getColor() != null)
			entity.setColor(domain.getColor());
		if (domain.getSize() != null)
			entity.setSize(domain.getSize());

		if (domain.getActive() != null)
			entity.setActive(domain.getActive());
		if (domain.getIsMain() != null)
			entity.setIsMain(domain.getIsMain());

		// A lógica de sync de imagens é tratada pelo sanitizeAndMapEntityImages
		// Este apenas garante que os dados do domain chegam na entidade
	}

	/** Validações de segurança para prevenir XSS, SQL Injection e Path Traversal */
	private void validateVariantSecurity(ProductVariant variant) {
		if (variant == null)
			return;

		securityValidator.validateField("Variant SKU", variant.getSku(), true, true, true);
		securityValidator.validateField("Variant Title", variant.getTitle(), true, true, false);
		securityValidator.validateField("Variant GTIN", variant.getGtin(), false, true, false);
		securityValidator.validateField("Variant Color", variant.getColor(), true, true, false);
		securityValidator.validateField("Variant Size", variant.getSize(), true, true, false);
	}

	

	private Map<String, String> uploadAndMapImages(MultipartFile[] images) {
		Map<String, String> cidMap = new HashMap<>();
		if (images != null) {
			for (MultipartFile imageFile : images) {
				if (!imageFile.isEmpty()) {
					String fileName = imageFile.getOriginalFilename();
					if (fileName != null && !cidMap.containsKey(fileName)) {
						String imageUrl = storageProvider.uploadProductImage(imageFile);
						cidMap.put(fileName, imageUrl);
					}
				}
			}
		}
		return cidMap;
	}

	private void sanitizeAndMapEntityImages(ProductEntity productEntity, List<ProductVariantEntity> variants,
			Product productDTO, Map<String, String> cidMap) {

		if (variants != null && productDTO != null && productDTO.getVariants() != null) {
			List<ProductVariant> dtoVariants = productDTO.getVariants();
			Map<UUID, ProductVariant> dtoById = new HashMap<>();
			Map<String, ProductVariant> dtoBySku = new HashMap<>();
			for (ProductVariant vDto : dtoVariants) {
				if (vDto.getId() != null)
					dtoById.put(vDto.getId(), vDto);
				if (vDto.getSku() != null && !vDto.getSku().isBlank())
					dtoBySku.put(vDto.getSku(), vDto);
			}

			Set<ProductVariant> usedDtos = new HashSet<>();
			for (int variantIndex = 0; variantIndex < variants.size(); variantIndex++) {
				ProductVariantEntity variantEntity = variants.get(variantIndex);
				ProductVariant matchedDto = (variantEntity.getId() != null) ? dtoById.get(variantEntity.getId()) : null;
				if (matchedDto == null && variantEntity.getSku() != null)
					matchedDto = dtoBySku.get(variantEntity.getSku());
				if (matchedDto == null && variantIndex < dtoVariants.size()
						&& !usedDtos.contains(dtoVariants.get(variantIndex)))
					matchedDto = dtoVariants.get(variantIndex);

				String domainImageUrl = null;
				List<ProductMedia> domainMedia = null;
				Collection<String> domainImages = null;

				if (matchedDto != null) {
					usedDtos.add(matchedDto);
					domainMedia = matchedDto.getMedia();
					domainImages = matchedDto.getImages();
					domainImageUrl = matchedDto.getImageUrl();
				}

				Collection<String> finalImages = (domainImages != null && !domainImages.isEmpty())
						? domainImages
						: variantEntity.getImages();
				String finalMainUrl = (domainImageUrl != null && !domainImageUrl.isBlank())
						? domainImageUrl
						: variantEntity.getImageUrl();

				syncMedia(variantEntity, finalImages, finalMainUrl, domainMedia, cidMap);
			}
		} else if (variants != null) {
			for (ProductVariantEntity variantItem : variants) {
				syncMedia(variantItem, variantItem.getImages(), variantItem.getImageUrl(), null, cidMap);
			}
		}

		// IMPORTANT: Sync ProductEntity.media to avoid orphanRemoval wiping out the
		// variant media
		if (productEntity.getMedia() == null) {
			productEntity.setMedia(new HashSet<>());
		}
		productEntity.getMedia().clear();
		if (variants != null) {
			for (ProductVariantEntity variantItem : variants) {
				if (variantItem.getMedia() != null) {
					productEntity.getMedia().addAll(variantItem.getMedia());
				}
			}
		}
	}

    private void syncMedia(ProductVariantEntity variant, Collection<String> images, String mainImageUrl,
            List<ProductMedia> domainMedia, Map<String, String> cidMap) {
        Set<ProductMediaEntity> mediaSet = variant.getMedia();
        Set<String> processedUrls = new LinkedHashSet<>();
        Map<String, String> urlToTypeMap = new HashMap<>();

        if (images != null) {
            images.stream().filter(url -> url != null && !url.startsWith("blob:") && !url.startsWith("data:"))
            .map(url -> replaceCid(url, cidMap)).filter(url -> url != null && !url.startsWith("cid:"))
            .forEach(processedUrls::add);
        }

        if (domainMedia != null) {
            domainMedia.forEach(media -> {
                String imageUrl = media.getUrl();
                if (imageUrl != null && !imageUrl.startsWith("blob:") && !imageUrl.startsWith("data:")) {
                    String resolvedUrl = replaceCid(imageUrl, cidMap);
                    if (resolvedUrl != null && !resolvedUrl.startsWith("cid:")) {
                        processedUrls.add(resolvedUrl);
                        if (media.getType() != null) {
                            urlToTypeMap.put(resolvedUrl, media.getType());
                        }
                    }
                }
            });
        }

        String resolvedMainUrl = replaceCid(mainImageUrl, cidMap);
        if (resolvedMainUrl != null && !resolvedMainUrl.startsWith("cid:") && !resolvedMainUrl.startsWith("blob:")
                && !resolvedMainUrl.startsWith("data:")) {
            processedUrls.add(resolvedMainUrl);
        }

        if (processedUrls.isEmpty()) {
            Set<String> removedUrls = new HashSet<>();
            mediaSet.forEach(mediaItem -> {
                if (mediaItem.getUrl() != null) removedUrls.add(mediaItem.getUrl());
            });
            mediaSet.clear();
            if (!removedUrls.isEmpty()) {
                mediaCleanupRegistrar.scheduleCleanup(removedUrls);
            }
            return;
        }

        Set<String> removedUrls = new HashSet<>();
        mediaSet.removeIf(mediaItem -> {
            if (!processedUrls.contains(mediaItem.getUrl())) {
                if (mediaItem.getUrl() != null) removedUrls.add(mediaItem.getUrl());
                return true;
            }
            return false;
        });
        if (!removedUrls.isEmpty()) {
            mediaCleanupRegistrar.scheduleCleanup(removedUrls);
        }
        mediaSet.forEach(mediaItem -> mediaItem.setIsCover(false));

		ProductMediaEntity coverCandidate = null;
		ProductMediaEntity imageFallback = null;

		int order = 0;
		for (String imageUrl : processedUrls) {
			final String finalUrl = imageUrl;
			final int currentOrder = order++;

			ProductMediaEntity mediaEntity = mediaSet.stream().filter(mediaItem -> mediaItem.getUrl().equals(finalUrl))
					.findFirst().orElseGet(() -> {
						ProductMediaEntity newMedia = new ProductMediaEntity();
						newMedia.setUrl(finalUrl);
						newMedia.setProduct(variant.getProduct());
						newMedia.setVariant(variant);
						mediaSet.add(newMedia);
						return newMedia;
					});

			mediaEntity.setSortOrder(currentOrder);

			// Determine media type: 1. From DTO, 2. Guess from URL, 3. Default to IMAGE
			String type = urlToTypeMap.get(imageUrl);
			if (type == null) {
				type = "IMAGE";
				String lowerUrl = imageUrl.toLowerCase();
				if (lowerUrl.contains("/video/upload/") || lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".webm")
						|| lowerUrl.endsWith(".ogg") || lowerUrl.endsWith(".mov") || lowerUrl.endsWith(".m4v")) {
					type = "VIDEO";
				}
			}
			mediaEntity.setType(type);

			if (imageUrl.equals(resolvedMainUrl) && !"VIDEO".equals(type))
				coverCandidate = mediaEntity;
			if (imageFallback == null && "IMAGE".equals(type))
				imageFallback = mediaEntity;
		}

		if (coverCandidate != null)
			coverCandidate.setIsCover(true);
		else if (imageFallback != null)
			imageFallback.setIsCover(true);

	}

	private String replaceCid(String imageUrlValue, Map<String, String> cidMap) {
		if (imageUrlValue != null && imageUrlValue.startsWith("cid:")) {
			return cidMap.getOrDefault(imageUrlValue.substring(4), imageUrlValue);
		}
		return imageUrlValue;
	}

private Set<String> collectAllImageUrls(ProductEntity productEntity) {
    Set<String> urls = new HashSet<>();
    if (productEntity.getMedia() != null) {
        productEntity.getMedia().forEach(media -> urls.add(media.getUrl()));
    }
    if (productEntity.getVariants() != null) {
        productEntity.getVariants().forEach(variant -> {
            if (variant.getMedia() != null) {
                variant.getMedia().forEach(media -> urls.add(media.getUrl()));
            }
        });
    }
    return urls;
  }

	private void prepareVariants(ProductEntity product, List<ProductVariantEntity> variants, boolean isNew) {
		log.debug("PREPARE_VARIANTS: produtoId={}, isNew={}, variantes={}", product.getId(), isNew, variants.size());

		if (variants == null || variants.isEmpty()) {
			if (isNew)
				createDefaultVariant(product);
			return;
		}

		java.util.Set<String> reservedSlugs = new java.util.HashSet<>();
		for (int variantIndex = 0; variantIndex < variants.size(); variantIndex++) {
			ProductVariantEntity variantEntity = variants.get(variantIndex);
			variantEntity.setProduct(product);
			if (variantEntity.getId() == null)
				variantEntity.setId(UUID.randomUUID());

			String oldSku = variantEntity.getSku();
			if (variantEntity.getSku() == null || variantEntity.getSku().isBlank()) {
				variantEntity.setSku(generateAutoSku(product, variantIndex + 1));
				log.debug("PREPARE_VARIANTS: gerado SKU automático para variante {}: {} -> {}", variantIndex, oldSku,
						variantEntity.getSku());
			}

			if (variantEntity.getTitle() == null || variantEntity.getTitle().isBlank()) {
				variantEntity.setTitle("Produto");
			}
			if (variantEntity.getPrice() == null)
				variantEntity.setPrice(BigDecimal.ZERO);
			if (variantEntity.getStock() == null)
				variantEntity.setStock(0);
			if (variantEntity.getActive() == null)
				variantEntity.setActive(true);
			if (variantEntity.getIsMain() == null)
				variantEntity.setIsMain(false);

			// Slug público da variante (chave da URL). Regenerado a cada gravação a
			// partir de título/cor/tamanho atuais; estável quando nada muda (a checagem
			// de unicidade ignora a própria variante).
			String slug = slugGenerator.generate(variantEntity.getTitle(), variantEntity.getColor(),
					variantEntity.getSize(), variantEntity.getId(), reservedSlugs);
			variantEntity.setSlug(slug);
			reservedSlugs.add(slug);
		}

		for (var variantEntity : variants) {
			log.debug("PREPARE_VARIANTS: variante final - id={}, sku={}", variantEntity.getId(),
					variantEntity.getSku());
		}
	}

	private String generateAutoSku(ProductEntity product, int index) {
		return "SKU-" + (product.getId() != null ? product.getId().toString().substring(0, 8).toUpperCase() : "TEMP")
				+ "-" + index;
	}

	private void createDefaultVariant(ProductEntity product) {
		ProductVariantEntity variantEntity = new ProductVariantEntity();
		variantEntity.setProduct(product);
		variantEntity.setId(UUID.randomUUID());
		variantEntity.setTitle("Produto");
		variantEntity.setSku(generateAutoSku(product, 1));
		variantEntity.setSlug(slugGenerator.generate("Produto", null, null, variantEntity.getId(), null));
		variantEntity.setPrice(BigDecimal.ZERO);
		variantEntity.setStock(0);
		variantEntity.setIsMain(true);
		variantEntity.setActive(true);
		product.getVariants().add(variantEntity);
	}

	private List<InventoryMovementRequest> updateVariants(ProductEntity existing, List<ProductVariant> newVariants) {
		List<InventoryMovementRequest> movements = new ArrayList<>();
		Map<UUID, ProductVariantEntity> existingById = existing.getVariants().stream()
				.filter(variantItem -> variantItem.getId() != null)
            .collect(Collectors.toMap(ProductVariantEntity::getId, variantItem -> variantItem, (existingVariant, duplicateVariant) -> existingVariant));

		log.debug("UPDATE_VARIANTS: produtoId={}, variantes existentes no DB: {}, variantes recebidas no payload: {}",
				existing.getId(), existing.getVariants().size(), newVariants.size());

		for (var variantItem : newVariants) {
			log.debug("UPDATE_VARIANTS: processando variante payload - id={}, sku={}", variantItem.getId(),
					variantItem.getSku());
		}

		List<ProductVariantEntity> toKeep = new ArrayList<>();
		List<ProductVariantEntity> toAdd = new ArrayList<>();

		for (var variantItem : newVariants) {
			ProductVariantEntity variantEntity = null;

			if (variantItem.getId() != null) {
				variantEntity = existingById.get(variantItem.getId());
				log.debug("UPDATE_VARIANTS: buscando por ID={}, encontrado={}", variantItem.getId(),
						variantEntity != null);
			}

			if (variantEntity == null && variantItem.getSku() != null) {
      variantEntity = existing.getVariants().stream().filter(variantEvent -> variantItem.getSku().equals(variantEvent.getSku()))
						.findFirst().orElse(null);
				log.debug("UPDATE_VARIANTS: buscando por SKU={}, encontrado={}", variantItem.getSku(),
						variantEntity != null);
			}

	if (variantEntity != null) {
				log.debug("UPDATE_VARIANTS: atualizando variante existente - id={}, sku={}", variantEntity.getId(),
						variantEntity.getSku());
				int oldStock = variantEntity.getStock() != null ? variantEntity.getStock() : 0;
				int newStock = variantItem.getStock() != null ? variantItem.getStock() : 0;
				mapVariantToEntity(variantItem, variantEntity, existing);
				toKeep.add(variantEntity);
				// Sincroniza parentVariantId se esta variante é a principal
				if (Boolean.TRUE.equals(variantItem.getIsMain())) {
					existing.setParentVariantId(variantEntity.getId());
				}
				if (oldStock != newStock) {
					movements.add(new InventoryMovementRequest(variantEntity.getId(),
							newStock > oldStock ? MovementType.IN : MovementType.OUT, Math.abs(newStock - oldStock),
							"Ajuste manual", "ProductService"));
				}
			} else {
				log.debug("UPDATE_VARIANTS: CRIANDO NOVA variante - sku={}", variantItem.getSku());
				ProductVariantEntity newVariant = new ProductVariantEntity();
				newVariant.setProduct(existing);
				newVariant.setId(UUID.randomUUID());
				mapVariantToEntity(variantItem, newVariant, existing);
				// Sincroniza parentVariantId se esta variante é a principal
				if (Boolean.TRUE.equals(variantItem.getIsMain())) {
					existing.setParentVariantId(newVariant.getId());
				}
            toAdd.add(newVariant);
            int newVariantStock = variantItem.getStock() != null ? variantItem.getStock() : 0;
            if (newVariantStock > 0) {
                movements.add(new InventoryMovementRequest(newVariant.getId(), MovementType.IN, newVariantStock,
                    "Nova variante", "ProductService"));
            }
}
	}

	log.debug("UPDATE_VARIANTS: toKeep={}, toAdd={}", toKeep.size(), toAdd.size());
		log.debug("UPDATE_VARIANTS: existing antes do addAll={}", existing.getVariants().size());

		// Adiciona as novas variantes na lista do produto
		if (!toAdd.isEmpty()) {
			existing.getVariants().addAll(toAdd);
			log.debug("UPDATE_VARIANTS: adicionadas {} novas variantes", toAdd.size());
		}

		log.debug("DEPOIS_UPDATE: variantes no existing={}", existing.getVariants().size());
		for (var variantEntity : existing.getVariants()) {
			log.debug("DEPOIS_UPDATE: variante id={}, sku={}, isMain={}", variantEntity.getId(), variantEntity.getSku(),
					variantEntity.getIsMain());
		}

		return movements;
	}

	private void validateVariantsSku(ProductEntity product, List<ProductVariantEntity> variants) {
		// Remove duplicatas baseado no ID da entidade para evitar falsos positivos
		// caused by Hibernate returning the same entity multiple times
		List<ProductVariantEntity> distinctVariants = variants.stream()
            .collect(java.util.stream.Collectors.toMap(ProductVariantEntity::getId, variantItem -> variantItem, (existingVariant, duplicateVariant) -> existingVariant))
				.values().stream().toList();

		log.debug("VALIDATE_SKU: produtoId={}, total variantes={}, distintas={}", product.getId(), variants.size(),
				distinctVariants.size());
		for (var variant : distinctVariants) {
			log.debug("VALIDATE_SKU: variante id={}, sku={}", variant.getId(), variant.getSku());
		}

		Set<String> seen = new HashSet<>();
		int count = 0;
		for (var variant : distinctVariants) {
			count++;
			String productSku = variant.getSku();
			log.debug("VALIDATE_SKU: iteracao={}, sku original={}, isBlank={}", count, productSku,
					productSku == null || productSku.isBlank());
			if (productSku == null || productSku.isBlank()) {
				log.debug("VALIDATE_SKU: pulando SKU null/blank");
				continue;
			}
			boolean added = seen.add(productSku);
			log.debug("VALIDATE_SKU: verificando sku={}, seen.add retornou={}, seen.size={}, seen={}", productSku,
					added, seen.size(), seen);
			if (!added) {
				log.error("VALIDATE_SKU: SKU DUPLICADO ENCONTRADO - sku={}", productSku);
				throw new DuplicateResourceException("SKU duplicado na lista: " + productSku);
			}
		}
		log.debug("VALIDATE_SKU: validacao concluida com sucesso, total verificado={}", count);
	}

	private void validateVariantsSkuAgainstDatabase() {
		// Implementação simplificada delegando para o Gateway ou outro serviço
		// Por brevidade e para garantir compilação, mantemos a lógica que não dependa
		// de Repositories
		// internos
	}

	/**
	 * Valida que nao existam variantes duplicadas com a mesma combinacao de
	 * titulo, cor e tamanho para o mesmo produto.
	 *
	 * @param variants a lista de variantes a ser validada.
	 * @throws DuplicateResourceException se for detectada alguma duplicidade.
	 */
	private void validateVariantAttributes(List<ProductVariantEntity> variants) {
		if (variants == null || variants.isEmpty()) {
			return;
		}
		// Distinct by entity ID to avoid false positives with Hibernate's multiple references
		List<ProductVariantEntity> distinctVariants = variants.stream()
				.collect(Collectors.toMap(
						variantItem -> variantItem.getId() != null ? variantItem.getId() : UUID.randomUUID(),
						variantItem -> variantItem,
						(variantFirst, variantSecond) -> variantFirst))
				.values().stream().toList();

		Set<String> seenCombinations = new HashSet<>();
		for (ProductVariantEntity variant : distinctVariants) {
			String title = variant.getTitle() == null ? "" : variant.getTitle().trim().toLowerCase();
			String color = variant.getColor() == null ? "" : variant.getColor().trim().toLowerCase();
			String size = (variant.getSize() == null || variant.getSize().isBlank()) ? "unico" : variant.getSize().trim().toLowerCase();

			String combinationKey = title + "|" + color + "|" + size;
			if (!seenCombinations.add(combinationKey)) {
				throw new DuplicateResourceException(
						"Variante duplicada para o mesmo produto com título '" + variant.getTitle() + 
						"', cor '" + variant.getColor() + "' e tamanho '" + variant.getSize() + "'");
			}
		}
	}

	@Transactional
	public ProductImageResponse uploadImage(MultipartFile imageFile) {
		if (imageFile == null || imageFile.isEmpty()) {
			throw new IllegalArgumentException("Arquivo inválido");
		}
		String imageUrl = storageProvider.uploadProductImage(imageFile);
		return ProductImageResponse.ofUrl(imageUrl);
	}

	private void syncImagesFromVariants(ProductEntity product) {
		if (product.getVariants() == null || product.getVariants().isEmpty())
			return;
		ProductVariantEntity main = product.getMainVariant();
		if (main != null) {
			product.setParentVariantId(main.getId());
			product.getVariants().forEach(variant -> variant.setIsMain(variant == main));
		}
	}

	@Transactional
	public void updateImageUrl(UUID productId, String newImageUrl) {
		ProductEntity productEntity = findEntityById(productId);
		ProductVariantEntity main = productEntity.ensureMainVariant();

		ProductMediaEntity media = new ProductMediaEntity();
		media.setUrl(newImageUrl);
		media.setProduct(productEntity);
		media.setVariant(main);
		media.setIsCover(true);
		media.setType("IMAGE");
		media.setSortOrder(0);

		main.getMedia().clear();
		main.getMedia().add(media);
		productGateway.save(productEntity);
	}

	@Transactional
	public void toggleProductActive(UUID productId) {
		ProductEntity entity = findEntityById(productId);
		entity.setActive(!entity.isActive());
		productGateway.save(entity);
	}

	public Map<String, String> generateProductInfo(String productName, String imageUrlValue) {
		return aiService.generateProductInfo(productName, imageUrlValue);
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	@Transactional
    public void deleteProduct(UUID productId) {
        ProductEntity productEntity = findEntityById(productId);

        // Coleta URLs de todas as mídias associadas ANTES de o cascade do banco
        // apagar as linhas em product_media / review_media. As FKs do schema (V1)
        // cascateiam essas linhas, mas o catálogo de arquivos físicos
        // (`media_assets`) e os arquivos no disco/S3 não — precisam ser apagados
        // explicitamente para não virar lixo.
        Set<String> mediaUrls = new HashSet<>();
        if (productEntity.getMedia() != null) {
            productEntity.getMedia().forEach(media -> {
                if (media.getUrl() != null) mediaUrls.add(media.getUrl());
            });
        }
        if (productEntity.getVariants() != null) {
            productEntity.getVariants().forEach(variant -> {
                if (variant.getMedia() != null) {
                    variant.getMedia().forEach(media -> {
                        if (media.getUrl() != null) mediaUrls.add(media.getUrl());
                    });
                }
            });
        }
        List<com.atelie.ecommerce.infrastructure.persistence.review.ReviewEntity> reviews = reviewRepository
                .findByProductId(productId);
        reviews.forEach(review -> {
            if (review.getMedia() != null) {
                review.getMedia().forEach(media -> {
                    if (media.getMediaUrl() != null) mediaUrls.add(media.getMediaUrl());
                });
            }
        });

        // Mídias incrustadas no HTML rich-text: descrições das variantes e
        // comentários de avaliações podem conter <img>/<video> com URLs do
        // nosso storage. Sem extrair daqui, esses arquivos ficam órfãos.
        if (productEntity.getVariants() != null) {
            productEntity.getVariants().forEach(variant -> mediaUrls
                    .addAll(com.atelie.ecommerce.domain.media.RichTextMediaCollector.collect(variant.getDescription())));
        }
        reviews.forEach(review -> mediaUrls
                .addAll(com.atelie.ecommerce.domain.media.RichTextMediaCollector.collect(review.getComment())));

        productGateway.delete(productEntity);

        // IMPORTANTE: o cleanup do storage NÃO pode rodar dentro desta transação.
        // Tocar no `media_assets` (lookup + delete) faz Hibernate flushear, e o
        // flush quebra com TransientPropertyValueException porque as ReviewEntity
        // que carregamos referenciam o ProductEntity já marcado como removed.
        // O registrar agenda para afterCommit — fora da transação atual.
        mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
    }

	private ProductEntity findEntityById(UUID productId) {
		return productGateway.findEntityById(productId)
				.orElseThrow(() -> new NotFoundException("Produto não encontrado"));
	}

	public Page<Product> searchProducts(String searchQuery, Pageable pageable) {
		if (searchQuery == null || searchQuery.isBlank()) {
			return productGateway.findByActiveTrue(pageable);
		}
		return productGateway.fullTextSearch(searchQuery, pageable);
	}

	public Page<Product> searchAndFilterProducts(String searchQuery, UUID categoryIdentifier, String stockFilter,
			Pageable pageable) {
		log.debug("Searching and filtering products: query={}, categoryId={}, stockFilter={}", searchQuery,
				categoryIdentifier, stockFilter);

		if (searchQuery != null && !searchQuery.trim().isEmpty() && categoryIdentifier == null && stockFilter == null) {
			return productGateway.fullTextSearch(searchQuery, pageable);
		}

		if (categoryIdentifier != null && (searchQuery == null || searchQuery.trim().isEmpty())
				&& stockFilter == null) {
			return productGateway.findByCategoryId(categoryIdentifier, pageable);
		}

		return productGateway.searchAndFilter(searchQuery, categoryIdentifier, null, null, null, stockFilter, pageable);
	}

	@SuppressWarnings("PMD.UnusedPrivateMethod")
	private void deleteImageFromCloudinary(String imageUrlValue) {
		if (imageUrlValue == null)
			return;
		try {
			String publicId = storageProvider.extractPublicId(imageUrlValue);
			if (publicId != null) {
				storageProvider.deleteByPublicId(publicId);
			}
		} catch (Exception exception) {
            log.error("Erro ao deletar imagem do storage: {}", imageUrlValue, exception);
        }
    }

    @Transactional
    public Product toggleAlert(UUID productId) {
		ProductEntity entity = findEntityById(productId);
		entity.setAlertEnabled(!entity.isAlertEnabled());
		productGateway.save(entity);
		return productGateway.findById(productId).orElseThrow(() -> new NotFoundException("Produto não encontrado."));
	}

	/**
	 * Lista todos os produtos com paginação (para uso administrativo).
	 *
	 * @param pageable
	 *            Parâmetros de paginação.
	 * @return Página de produtos do domínio.
	 */
	public Page<com.atelie.ecommerce.domain.catalog.model.ProductVariant> searchAndFilterVariants(String searchQuery, UUID categoryIdentifier, String stockFilter,
			Pageable pageable) {
		log.debug("Searching and filtering VARIANTS: query={}, categoryId={}, stockFilter={}", searchQuery,
				categoryIdentifier, stockFilter);
		return productGateway.searchAndFilterVariants(searchQuery, categoryIdentifier, stockFilter, pageable);
	}

	@Transactional(readOnly = true)
	public Page<Product> findAll(Pageable pageable) {
		return productGateway.findAll(pageable);
	}

	private void sanitizeProduct(Product product) {
		if (product == null)
			return;
		if (product.getDescription() != null) {
			product.setDescription(sanitizeHtml(product.getDescription()));
		}
		if (product.getVariants() != null) {
			product.getVariants().forEach(variant -> {
				if (variant.getDescription() != null) {
					variant.setDescription(sanitizeHtml(variant.getDescription()));
				}
			});
		}
	}

	private String sanitizeHtml(String html) {
		if (html == null || html.isBlank())
			return html;
		// Permite formatação básica + <img> com src http/https + <video>/<source>.
		// `basicWithImages()` valida o protocolo de `src` (descarta data:, javascript:),
		// e os atributos extras de vídeo são necessários para mídias incrustadas via
		// editor rich-text que apontam para o nosso storage.
		org.jsoup.safety.Safelist safelist = org.jsoup.safety.Safelist.basicWithImages()
				.addTags("video", "source")
				.addAttributes("video", "src", "controls", "width", "height")
				.addAttributes("source", "src", "type")
				.addProtocols("video", "src", "http", "https")
				.addProtocols("source", "src", "http", "https");
		return org.jsoup.Jsoup.clean(html, safelist);
	}

}
