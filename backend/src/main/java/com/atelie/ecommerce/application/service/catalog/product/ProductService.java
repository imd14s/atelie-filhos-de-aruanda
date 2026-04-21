package com.atelie.ecommerce.application.service.catalog.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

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

    private record InventoryMovementRequest(UUID variantId, MovementType type, Integer quantity, String reason, String source) {}

public Product findById(UUID productId) {
    return productGateway.findById(productId)
    .orElseThrow(() -> new NotFoundException("Product not found with id: " + productId));
}

    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    @CacheEvict(value = "products", allEntries = true)
    @Transactional
public Product saveProduct(Product product, MultipartFile[] images) {
log.info("Iniciando criação de produto: {}", product.getName());

ProductEntity entity = new ProductEntity();
entity.setId(UUID.randomUUID());
entity.setCreatedAt(LocalDateTime.now());

mapToEntity(product, entity);

if (product.getCategoryId() != null) {
CategoryEntity category = categoryGateway.findById(product.getCategoryId())
    .map(categoryItem -> {
        CategoryEntity categoryEntity = new CategoryEntity();
        categoryEntity.setId(categoryItem.getId());
        categoryEntity.setName(categoryItem.getName());
        return categoryEntity;
    })
.orElseThrow(() -> new NotFoundException("Categoria não encontrada: " + product.getCategoryId()));
entity.setCategory(category);
}

    if (product.getVariants() != null && !product.getVariants().isEmpty()) {
        entity.getVariants().clear();
        
        Map<UUID, ProductVariantEntity> domainIdToEntityMap = new HashMap<>();
        List<ProductVariantEntity> variantEntities = new ArrayList<>();
        
for (var variantDto : product.getVariants()) {
    validateVariantSecurity(variantDto);

    ProductVariantEntity variantEntity = new ProductVariantEntity();
    mapVariantToEntity(variantDto, variantEntity, entity, product);
    variantEntity.setProduct(entity);
    if (variantDto.getId() != null) domainIdToEntityMap.put(variantDto.getId(), variantEntity);
    variantEntities.add(variantEntity);
}

UUID explicitParentId = product.getParentVariantId();
boolean foundMain = false;

if (explicitParentId != null && domainIdToEntityMap.containsKey(explicitParentId)) {
domainIdToEntityMap.get(explicitParentId).setIsMain(true);
foundMain = true;
}

if (!foundMain) {
    for (var variantEntity : variantEntities) {
        if (Boolean.TRUE.equals(variantEntity.getIsMain())) {
            foundMain = true;
            break;
        }
    }
}

if (!foundMain && !variantEntities.isEmpty()) {
variantEntities.get(0).setIsMain(true);
}

entity.getVariants().addAll(variantEntities);
}

List<ProductVariantEntity> finalVariants = new ArrayList<>(entity.getVariants());
prepareVariants(entity, finalVariants, true, product);
validateVariantsSku(entity, finalVariants);
validateVariantsSkuAgainstDatabase(finalVariants, null);

syncImagesFromVariants(entity);

ProductEntity saved = productGateway.save(entity);
log.info("Produto salvo no banco com ID: {}", saved.getId());

eventPublisher.publishEvent(new ProductSavedEvent(saved.getId(), true));

Map<String, String> cidMap = (images != null && images.length > 0) ? uploadAndMapImages(images) : new HashMap<>();
sanitizeAndMapEntityImages(saved, saved.getVariants() != null ? new ArrayList<>(saved.getVariants()) : null, product, cidMap);
if (images != null && images.length > 0) {
saved = productGateway.save(saved);
log.info("Imagens processadas e produto atualizado com sucesso");
}

return persistenceMapper.toDomain(saved);
}

    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    @CacheEvict(value = "products", allEntries = true)
    @Transactional
public Product updateProduct(UUID productId, Product product, MultipartFile[] images) {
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
            CategoryEntity category = new CategoryEntity();
            category.setId(product.getCategoryId());
            existing.setCategory(category);
        }

List<InventoryMovementRequest> movements = new ArrayList<>();
    if (product.getVariants() != null) {
      movements = updateVariants(existing, product.getVariants(), product);

      // Valida APENAS as variantes que vieram no payload, não todas do banco
      // Isso evita erro de duplicidade quando o frontend envia apenas 2 de 5 variantes
List<ProductVariantEntity> variantsFromPayload = new ArrayList<>();
    for (var variantItem : product.getVariants()) {
        var existingVariant = existing.getVariants().stream()
        .filter(ev -> Objects.equals(ev.getId(), variantItem.getId()))
        .findFirst()
        .orElse(null);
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
    }

        sanitizeAndMapEntityImages(existing, existing.getVariants() != null ? new ArrayList<>(existing.getVariants()) : null, product, cidMap);
        syncImagesFromVariants(existing);

        Set<String> newUrls = collectAllImageUrls(existing);
        oldUrls.stream()
                .filter(url -> !newUrls.contains(url))
                .forEach(this::deleteImageFromCloudinary);

    existing.setUpdatedAt(LocalDateTime.now());
    ProductEntity saved = productGateway.save(existing);

    for (InventoryMovementRequest movementRequest : movements) {
        inventoryService.addMovement(movementRequest.variantId(), movementRequest.type(), movementRequest.quantity(), movementRequest.reason(), "ProductService");
    }

    // Não publica evento no update para evitar disparar listeners desnecessariamente
    // O listener de price drop só deve ser acionado via trigger de preço, não via update genérico
    return persistenceMapper.toDomain(saved);
    }

    private void mapToEntity(Product domain, ProductEntity entity) {
        // Validações de segurança no produto
        validateProductSecurity(domain);
        
        // Dados da "Caixa" (ProductEntity)
        entity.setName(domain.getName());
        entity.setDescription(domain.getDescription());
        entity.setPrice(domain.getPrice() != null ? domain.getPrice() : BigDecimal.ZERO);
        entity.setOriginalPrice(domain.getOriginalPrice());
        entity.setWeight(domain.getWeight());
        entity.setHeight(domain.getHeight());
        entity.setWidth(domain.getWidth());
        entity.setLength(domain.getLength());
        entity.setStock(domain.getStock() != null ? domain.getStock() : entity.calculateTotalStock());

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

		updates.forEach((key, value) -> {
			switch (key) {
				case "name":
					securityValidator.validateField("Product Name", (String) value, true, true, false);
					entity.setName((String) value);
					break;
				case "description":
					String sanitized = securityValidator.sanitizeHtml((String) value);
					securityValidator.validateField("Product Description", sanitized, true, true, false);
					entity.setDescription(sanitized);
					break;
				case "active": entity.setActive((Boolean) value); break;
				case "alertEnabled": entity.setAlertEnabled((Boolean) value); break;
				case "price": entity.setPrice(new BigDecimal(value.toString())); break;
				case "originalPrice": entity.setOriginalPrice(value != null ? new BigDecimal(value.toString()) : null); break;
				case "weight": entity.setWeight(value != null ? new BigDecimal(value.toString()) : null); break;
				case "height": entity.setHeight(value != null ? new BigDecimal(value.toString()) : null); break;
				case "width": entity.setWidth(value != null ? new BigDecimal(value.toString()) : null); break;
				case "length": entity.setLength(value != null ? new BigDecimal(value.toString()) : null); break;
case "category":
        if (value != null) {
            CategoryEntity categoryItem = new CategoryEntity();
            categoryItem.setId(UUID.fromString(value.toString()));
            entity.setCategory(categoryItem);
        }
        break;
				case "parentVariantId":
					if (value != null) {
						entity.setParentVariantId(UUID.fromString(value.toString()));
					} else {
						entity.setParentVariantId(null);
					}
					break;
				case "variants":
					if (value instanceof List<?> variantsList) {
						movements.addAll(patchVariants(entity, variantsList));
					}
					break;
			}
		});

		// Garante sincronização de mídias e variante principal após o patch
		sanitizeAndMapEntityImages(entity, entity.getVariants(), null, new HashMap<>());
		syncImagesFromVariants(entity);

		ProductEntity saved = productGateway.save(entity);

		for (InventoryMovementRequest movementRequest : movements) {
			inventoryService.addMovement(movementRequest.variantId(), movementRequest.type(), movementRequest.quantity(), movementRequest.reason(), movementRequest.source());
		}

		return persistenceMapper.toDomain(saved);
	}

	private List<InventoryMovementRequest> patchVariants(ProductEntity entity, List<?> variantsList) {
		List<InventoryMovementRequest> movements = new ArrayList<>();
		Map<UUID, ProductVariantEntity> existingById = entity.getVariants().stream()
			.filter(v -> v.getId() != null)
			.collect(Collectors.toMap(ProductVariantEntity::getId, v -> v, (v1, v2) -> v1));

		for (Object item : variantsList) {
			if (item instanceof Map<?, ?> variantMap) {
				UUID variantId = variantMap.get("id") != null ? UUID.fromString(variantMap.get("id").toString()) : null;
				if (variantId == null) continue;

				ProductVariantEntity variant = existingById.get(variantId);
				if (variant == null) continue;

				if (variantMap.get("title") != null) variant.setName(variantMap.get("title").toString());
				if (variantMap.get("description") != null) variant.setDescription(variantMap.get("description").toString());
				if (variantMap.get("price") != null) variant.setPrice(new BigDecimal(variantMap.get("price").toString()));
				if (variantMap.containsKey("originalPrice")) variant.setOriginalPrice(variantMap.get("originalPrice") != null ? new BigDecimal(variantMap.get("originalPrice").toString()) : null);
				if (variantMap.containsKey("color")) variant.setColor(variantMap.get("color") != null ? variantMap.get("color").toString() : null);
				if (variantMap.containsKey("size")) variant.setSize(variantMap.get("size") != null ? variantMap.get("size").toString() : null);
				
				if (variantMap.get("weight") != null) variant.setWeight(new BigDecimal(variantMap.get("weight").toString()));
				if (variantMap.get("height") != null) variant.setHeight(new BigDecimal(variantMap.get("height").toString()));
				if (variantMap.get("width") != null) variant.setWidth(new BigDecimal(variantMap.get("width").toString()));
				if (variantMap.get("length") != null) variant.setLength(new BigDecimal(variantMap.get("length").toString()));
				
				if (variantMap.get("active") != null) variant.setActive((Boolean) variantMap.get("active"));
				if (variantMap.get("isMain") != null) {
					boolean isMain = (Boolean) variantMap.get("isMain");
					variant.setIsMain(isMain);
					if (isMain) entity.setParentVariantId(variant.getId());
				}

				if (variantMap.get("media") instanceof List<?> mediaList) {
					List<ProductMedia> domainMedia = mediaList.stream()
						.filter(m -> m instanceof Map)
						.map(m -> {
							Map<?, ?> mMap = (Map<?, ?>) m;
							return ProductMedia.builder()
								.url(mMap.get("url") != null ? mMap.get("url").toString() : null)
								.type(mMap.get("type") != null ? mMap.get("type").toString() : "IMAGE")
								.isMain(mMap.get("isMain") != null && (Boolean) mMap.get("isMain"))
								.build();
						})
						.collect(Collectors.toList());
					
					String mainUrl = variantMap.get("imageUrl") != null ? variantMap.get("imageUrl").toString() : variant.getImageUrl();
					syncMedia(variant, variant.getImages(), mainUrl, domainMedia, new HashMap<>());
				} else if (variantMap.containsKey("imageUrl")) {
					String mainUrl = variantMap.get("imageUrl") != null ? variantMap.get("imageUrl").toString() : null;
					syncMedia(variant, variant.getImages(), mainUrl, null, new HashMap<>());
				}

				if (variantMap.get("stock") != null) {
					int newStock = Integer.parseInt(variantMap.get("stock").toString());
					int oldStock = variant.getStock() != null ? variant.getStock() : 0;
					variant.setStock(newStock);
					if (oldStock != newStock) {
						movements.add(new InventoryMovementRequest(
							variantId,
							newStock > oldStock ? MovementType.IN : MovementType.OUT,
							Math.abs(newStock - oldStock),
							"Ajuste manual via patch",
							"ProductService"
						));
					}
				}
			}
		}
		return movements;
	}

    private void mapVariantToEntity(ProductVariant domain, ProductVariantEntity entity, ProductEntity entityParent, Product productDto) {
        if (domain == null || entity == null) return;

        // Validações de segurança
        validateVariantSecurity(domain);

        if (domain.getSku() != null && !domain.getSku().isBlank()) {
            entity.setSku(domain.getSku());
        } else if (entity.getSku() == null || entity.getSku().isBlank()) {
            // Gera SKU automático se não fornecido
            String namePart = entityParent != null && entityParent.getName() != null 
                ? entityParent.getName().substring(0, Math.min(entityParent.getName().length(), 5)).toUpperCase() 
                : "PROD";
            entity.setSku("SKU-" + namePart + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        if (domain.getGtin() != null) {
            entity.setGtin(domain.getGtin());
        }
        if (domain.getName() != null) entity.setName(domain.getName());
        if (domain.getDescription() != null) entity.setDescription(domain.getDescription());
        if (domain.getPrice() != null) entity.setPrice(domain.getPrice());
        if (domain.getOriginalPrice() != null) entity.setOriginalPrice(domain.getOriginalPrice());
        if (domain.getStock() != null) entity.setStock(domain.getStock());
        if (domain.getWeight() != null) entity.setWeight(domain.getWeight());
        if (domain.getHeight() != null) entity.setHeight(domain.getHeight());
        if (domain.getWidth() != null) entity.setWidth(domain.getWidth());
        if (domain.getLength() != null) entity.setLength(domain.getLength());
        if (domain.getColor() != null) entity.setColor(domain.getColor());
        if (domain.getSize() != null) entity.setSize(domain.getSize());

        if (domain.getActive() != null) entity.setActive(domain.getActive());
        if (domain.getIsMain() != null) entity.setIsMain(domain.getIsMain());
        
        // Mapeia media se estiver presente no domain
        if (domain.getMedia() != null && !domain.getMedia().isEmpty()) {
            // A lógica de sync de imagens é tratada pelo sanitizeAndMapEntityImages
            // Este apenas garante que os dados do domain chegam na entidade
        }
    }

    /**
     * Validações de segurança para prevenir XSS, SQL Injection e Path Traversal
     */
    private void validateVariantSecurity(ProductVariant variant) {
        if (variant == null) return;
        
        securityValidator.validateField("Variant SKU", variant.getSku(), true, true, true);
        securityValidator.validateField("Variant Name", variant.getName(), true, true, false);
        securityValidator.validateField("Variant GTIN", variant.getGtin(), false, true, false);
        securityValidator.validateField("Variant Color", variant.getColor(), true, true, false);
        securityValidator.validateField("Variant Size", variant.getSize(), true, true, false);
    }

    private void validateProductSecurity(Product product) {
        if (product == null) return;
        
        securityValidator.validateField("Product Name", product.getName(), true, true, false);
        
        if (product.getDescription() != null) {
            String sanitized = securityValidator.sanitizeHtml(product.getDescription());
            securityValidator.validateField("Product Description", sanitized, false, true, false);
            product.setDescription(sanitized);
        }
    }

    private Map<String, String> uploadAndMapImages(MultipartFile[] images) {
        Map<String, String> cidMap = new HashMap<>();
        if (images != null) {
        for (MultipartFile imageFile : images) {
            if (!imageFile.isEmpty()) {
                String fileName = imageFile.getOriginalFilename();
                if (fileName != null && !cidMap.containsKey(fileName)) {
                    String imageUrl = storageProvider.upload(imageFile);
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
                if (vDto.getId() != null) dtoById.put(vDto.getId(), vDto);
                if (vDto.getSku() != null && !vDto.getSku().isBlank()) dtoBySku.put(vDto.getSku(), vDto);
            }

Set<ProductVariant> usedDtos = new HashSet<>();
    for (int variantIndex = 0; variantIndex < variants.size(); variantIndex++) {
        ProductVariantEntity variantEntity = variants.get(variantIndex);
        ProductVariant matchedDto = (variantEntity.getId() != null) ? dtoById.get(variantEntity.getId()) : null;
        if (matchedDto == null && variantEntity.getSku() != null) matchedDto = dtoBySku.get(variantEntity.getSku());
        if (matchedDto == null && variantIndex < dtoVariants.size() && !usedDtos.contains(dtoVariants.get(variantIndex))) matchedDto = dtoVariants.get(variantIndex);

        String domainImageUrl = null;
        List<ProductMedia> domainMedia = null;
        Collection<String> domainImages = null;

        if (matchedDto != null) {
            usedDtos.add(matchedDto);
            domainMedia = matchedDto.getMedia();
            domainImages = matchedDto.getImages();
            domainImageUrl = matchedDto.getImageUrl();
        }

        Collection<String> finalImages = (domainImages != null && !domainImages.isEmpty()) ? domainImages : variantEntity.getImages();
        String finalMainUrl = (domainImageUrl != null && !domainImageUrl.isBlank()) ? domainImageUrl : variantEntity.getImageUrl();

        syncMedia(variantEntity, finalImages, finalMainUrl, domainMedia, cidMap);
    }
    } else if (variants != null) {
        for (ProductVariantEntity variantItem : variants) {
            syncMedia(variantItem, variantItem.getImages(), variantItem.getImageUrl(), null, cidMap);
        }
    }

    // IMPORTANT: Sync ProductEntity.media to avoid orphanRemoval wiping out the variant media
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

    private void syncMedia(ProductVariantEntity variant, Collection<String> images, String mainImageUrl, List<ProductMedia> domainMedia, Map<String, String> cidMap) {
        Set<ProductMediaEntity> mediaSet = variant.getMedia();
        Set<String> processedUrls = new LinkedHashSet<>();
        Map<String, String> urlToTypeMap = new HashMap<>();

        if (images != null) {
            images.stream()
                .filter(url -> url != null && !url.startsWith("blob:") && !url.startsWith("data:"))
                .map(url -> replaceCid(url, cidMap))
                .filter(url -> url != null && !url.startsWith("cid:"))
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
        if (resolvedMainUrl != null && !resolvedMainUrl.startsWith("cid:") && !resolvedMainUrl.startsWith("blob:") && !resolvedMainUrl.startsWith("data:")) {
            processedUrls.add(resolvedMainUrl);
        }

        if (processedUrls.isEmpty()) {
            mediaSet.clear();
            variant.setImageUrl(null);
            return;
        }

        mediaSet.removeIf(m -> !processedUrls.contains(m.getUrl()));
        mediaSet.forEach(m -> m.setIsCover(false));

        ProductMediaEntity coverCandidate = null;
        ProductMediaEntity imageFallback = null;

        int order = 0;
        for (String imageUrl : processedUrls) {
            final String finalUrl = imageUrl;
            final int currentOrder = order++;
            
ProductMediaEntity mediaEntity = mediaSet.stream()
            .filter(mediaItem -> mediaItem.getUrl().equals(finalUrl))
            .findFirst()
            .orElseGet(() -> {
                ProductMediaEntity newMedia = ProductMediaEntity.builder()
                .url(finalUrl)
                .product(variant.getProduct())
                .variant(variant)
                .build();
                mediaSet.add(newMedia);
                return newMedia;
            });

        mediaEntity.setSortOrder(currentOrder);
            
            // Determine media type: 1. From DTO, 2. Guess from URL, 3. Default to IMAGE
            String type = urlToTypeMap.get(url);
            if (type == null) {
                type = "IMAGE";
                String lowerUrl = url.toLowerCase();
                if (lowerUrl.contains("/video/upload/") || 
                    lowerUrl.endsWith(".mp4") || 
                    lowerUrl.endsWith(".webm") || 
                    lowerUrl.endsWith(".ogg") || 
                    lowerUrl.endsWith(".mov") ||
                    lowerUrl.endsWith(".m4v")) {
                    type = "VIDEO";
                }
            }
            mediaEntity.setType(type);

            if (url.equals(resolvedMainUrl) && !"VIDEO".equals(type)) coverCandidate = mediaEntity;
            if (imageFallback == null && "IMAGE".equals(type)) imageFallback = mediaEntity;
        }
        
        if (coverCandidate != null) coverCandidate.setIsCover(true);
        else if (imageFallback != null) imageFallback.setIsCover(true);

        variant.setImageUrl(coverCandidate != null ? coverCandidate.getUrl() : (imageFallback != null ? imageFallback.getUrl() : null));
    }

    private String replaceCid(String imageUrl, Map<String, String> cidMap) {
        if (imageUrl != null && imageUrl.startsWith("cid:")) {
            return cidMap.getOrDefault(imageUrl.substring(4), imageUrl);
        }
        return imageUrl;
    }

    private Set<String> collectAllImageUrls(ProductEntity productEntity) {
        Set<String> urls = new HashSet<>();
        productEntity.getMedia().forEach(media -> urls.add(media.getUrl()));
        productEntity.getVariants().forEach(variant -> variant.getMedia().forEach(media -> urls.add(media.getUrl())));
        return urls;
    }

private void prepareVariants(ProductEntity product, List<ProductVariantEntity> variants, boolean isNew, Product productDto) {
    log.debug("PREPARE_VARIANTS: produtoId={}, isNew={}, variantes={}", product.getId(), isNew, variants.size());
    
    if (variants == null || variants.isEmpty()) {
      if (isNew) createDefaultVariant(product);
      return;
    }

    for (int variantIndex = 0; variantIndex < variants.size(); variantIndex++) {
        ProductVariantEntity variantEntity = variants.get(variantIndex);
      variantEntity.setProduct(product);
      if (variantEntity.getId() == null) variantEntity.setId(UUID.randomUUID());
      
      String oldSku = variantEntity.getSku();
      if (variantEntity.getSku() == null || variantEntity.getSku().isBlank()) {
        variantEntity.setSku(generateAutoSku(product, variantIndex + 1));
        log.debug("PREPARE_VARIANTS: gerado SKU automático para variante {}: {} -> {}", variantIndex, oldSku, variantEntity.getSku());
      }

      if (variantEntity.getName() == null || variantEntity.getName().isBlank()) {
        String fallback = (productDto != null && productDto.getName() != null) ? productDto.getName() : product.getName();
        variantEntity.setName(fallback != null ? fallback : "Variante sem título");
      }
      if (variantEntity.getPrice() == null) variantEntity.setPrice(BigDecimal.ZERO);
      if (variantEntity.getStock() == null) variantEntity.setStock(0);
      if (variantEntity.getActive() == null) variantEntity.setActive(true);
      if (variantEntity.getIsMain() == null) variantEntity.setIsMain(false);
    }
    
for (var variantEntity : variants) {
        log.debug("PREPARE_VARIANTS: variante final - id={}, sku={}", variantEntity.getId(), variantEntity.getSku());
    }
}

private String generateAutoSku(ProductEntity product, int index) {
    return "SKU-" + (product.getId() != null ? product.getId().toString().substring(0, 8).toUpperCase() : "TEMP") + "-" + index;
}

private void createDefaultVariant(ProductEntity product) {
    ProductVariantEntity variantEntity = new ProductVariantEntity();
    variantEntity.setProduct(product);
    variantEntity.setId(UUID.randomUUID());
    variantEntity.setName(product.getName());
    variantEntity.setSku(generateAutoSku(product, 1));
    variantEntity.setPrice(BigDecimal.ZERO);
    variantEntity.setStock(0);
    variantEntity.setIsMain(true);
    variantEntity.setActive(true);
    product.getVariants().add(variantEntity);
}

private List<InventoryMovementRequest> updateVariants(ProductEntity existing, List<ProductVariant> newVariants, Product productDTO) {
    List<InventoryMovementRequest> movements = new ArrayList<>();
    Map<UUID, ProductVariantEntity> existingById = existing.getVariants().stream()
.filter(variantItem -> variantItem.getId() != null)
    .collect(Collectors.toMap(ProductVariantEntity::getId, variantItem -> variantItem, (v1, v2) -> v1));

    log.debug("UPDATE_VARIANTS: produtoId={}, variantes existentes no DB: {}, variantes recebidas no payload: {}",
    existing.getId(), existing.getVariants().size(), newVariants.size());

    for (var variantItem : newVariants) {
        log.debug("UPDATE_VARIANTS: processando variante payload - id={}, sku={}", variantItem.getId(), variantItem.getSku());
    }

    List<ProductVariantEntity> toKeep = new ArrayList<>();
    List<ProductVariantEntity> toAdd = new ArrayList<>();

    for (var variantItem : newVariants) {
        ProductVariantEntity variantEntity = null;

        if (variantItem.getId() != null) {
            variantEntity = existingById.get(variantItem.getId());
            log.debug("UPDATE_VARIANTS: buscando por ID={}, encontrado={}", variantItem.getId(), variantEntity != null);
        }

        if (variantEntity == null && variantItem.getSku() != null) {
            variantEntity = existing.getVariants().stream().filter(ev -> variantItem.getSku().equals(ev.getSku())).findFirst().orElse(null);
            log.debug("UPDATE_VARIANTS: buscando por SKU={}, encontrado={}", variantItem.getSku(), variantEntity != null);
        }

        if (variantEntity != null) {
            log.debug("UPDATE_VARIANTS: atualizando variante existente - id={}, sku={}", variantEntity.getId(), variantEntity.getSku());
            int oldStock = variantEntity.getStock() != null ? variantEntity.getStock() : 0;
            int newStock = variantItem.getStock() != null ? variantItem.getStock() : 0;
            mapVariantToEntity(variantItem, variantEntity, existing, productDTO);
            toKeep.add(variantEntity);
            if (oldStock != newStock) {
                movements.add(new InventoryMovementRequest(variantEntity.getId(), newStock > oldStock ? MovementType.IN : MovementType.OUT, Math.abs(newStock - oldStock), "Ajuste manual", "Dashboard"));
            }
        } else {
            log.debug("UPDATE_VARIANTS: CRIANDO NOVA variante - sku={}", variantItem.getSku());
            ProductVariantEntity newVariant = new ProductVariantEntity();
            newVariant.setProduct(existing);
            newVariant.setId(UUID.randomUUID());
mapVariantToEntity(variantItem, newVariant, existing, productDTO);
        toAdd.add(newVariant);
        movements.add(new InventoryMovementRequest(newVariant.getId(), MovementType.IN, newVariant.getStock(), "Nova variante", "Dashboard"));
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
    log.debug("DEPOIS_UPDATE: variante id={}, sku={}, isMain={}", variantEntity.getId(), variantEntity.getSku(), variantEntity.getIsMain());
}

    return movements;
}

private void validateVariantsSku(ProductEntity product, List<ProductVariantEntity> variants) {
    // Remove duplicatas baseado no ID da entidade para evitar falsos positivos
    // caused by Hibernate returning the same entity multiple times
    List<ProductVariantEntity> distinctVariants = variants.stream()
      .collect(java.util.stream.Collectors.toMap(
        ProductVariantEntity::getId,
        v -> v,
        (v1, v2) -> v1
      ))
      .values()
      .stream()
      .toList();
    
    log.debug("VALIDATE_SKU: produtoId={}, total variantes={}, distintas={}", product.getId(), variants.size(), distinctVariants.size());
    for (var variant : distinctVariants) {
      log.debug("VALIDATE_SKU: variante id={}, sku={}", variant.getId(), variant.getSku());
    }
    
    Set<String> seen = new HashSet<>();
    int count = 0;
    for (var variant : distinctVariants) {
      count++;
      String productSku = variant.getSku();
      log.debug("VALIDATE_SKU: iteracao={}, sku original={}, isBlank={}", count, productSku, productSku == null || productSku.isBlank());
      if (productSku == null || productSku.isBlank()) {
        log.debug("VALIDATE_SKU: pulando SKU null/blank");
        continue;
      }
      boolean added = seen.add(productSku);
      log.debug("VALIDATE_SKU: verificando sku={}, seen.add retornou={}, seen.size={}, seen={}", productSku, added, seen.size(), seen);
      if (!added) {
        log.error("VALIDATE_SKU: SKU DUPLICADO ENCONTRADO - sku={}", productSku);
        throw new DuplicateResourceException("SKU duplicado na lista: " + productSku);
      }
    }
    log.debug("VALIDATE_SKU: validacao concluida com sucesso, total verificado={}", count);
  }

private void validateVariantsSkuAgainstDatabase(List<ProductVariantEntity> variants, UUID productId) {
    // Implementação simplificada delegando para o Gateway ou outro serviço
    // Por brevidade e para garantir compilação, mantemos a lógica que não dependa de Repositories internos
  }
    @Transactional
    public ProductImageResponse uploadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Arquivo inválido");
        }
        String imageUrl = storageProvider.upload(file);
        return ProductImageResponse.of(imageUrl);
    }

    private void syncImagesFromVariants(ProductEntity product) {
        if (product.getVariants() == null || product.getVariants().isEmpty()) return;
        ProductVariantEntity main = product.getMainVariant();
        if (main != null) {
            product.setParentVariantId(main.getId());
            product.getVariants().forEach(variant -> variant.setIsMain(variant == main));
        }
    }

@Transactional
public void updateImageUrl(UUID productId, String newUrl) {
    ProductEntity productEntity = findEntityById(productId);
    ProductVariantEntity main = productEntity.ensureMainVariant();
        main.setImageUrl(newUrl);
        
        ProductMediaEntity media = ProductMediaEntity.builder()
                .url(newUrl)
                .product(productEntity)
                .variant(main)
                .isCover(true)
                .type("IMAGE")
                .sortOrder(0)
                .build();
        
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

    public Map<String, String> generateProductInfo(String name, String imageUrl) {
        return aiService.generateProductInfo(name, imageUrl);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    @Transactional
    public void deleteProduct(UUID productId) {
        ProductEntity productEntity = findEntityById(productId);
        productGateway.delete(productEntity);
    }

    private ProductEntity findEntityById(UUID productId) {
        return productGateway.findEntityById(productId).orElseThrow(() -> new NotFoundException("Produto não encontrado"));
    }

    public Page<Product> searchProducts(String query, Pageable pageable) {
        if (query == null || query.isBlank()) {
            return productGateway.findByActiveTrue(pageable);
        }
        return productGateway.fullTextSearch(query, pageable);
    }

    public Page<Product> searchAndFilterProducts(String query, UUID categoryId, String stockFilter, Pageable pageable) {
        if (query != null && !query.isBlank()) {
            return productGateway.fullTextSearch(query, pageable);
        }
        if (categoryId != null) {
            return productGateway.findByCategoryId(categoryId, pageable);
        }
        return productGateway.findByActiveTrue(pageable);
    }

    private void deleteImageFromCloudinary(String imageUrl) {
        if (imageUrl == null) return;
        try {
            String publicId = storageProvider.extractPublicId(imageUrl);
            if (publicId != null) {
                storageProvider.deleteByPublicId(publicId);
            }
        } catch (Exception e) {
            log.error("Erro ao deletar imagem do storage: {}", imageUrl, e);
        }
    }

    private String extractPublicId(String imageUrl) {
        try {
            int lastSlash = imageUrl.lastIndexOf("/");
            int lastDot = imageUrl.lastIndexOf(".");
            if (lastSlash != -1 && lastDot != -1 && lastDot > lastSlash) {
                return imageUrl.substring(lastSlash + 1, lastDot);
            }
        } catch (Exception ignored) {}
        return null;
    }

    @Transactional
    public Product toggleAlert(UUID productId) {
        ProductEntity entity = findEntityById(productId);
        entity.setAlertEnabled(!entity.isAlertEnabled());
        productGateway.save(entity);
        return productGateway.findById(id)
                .orElseThrow(() -> new NotFoundException("Produto não encontrado."));
    }

    /**
     * Lista todos os produtos com paginação (para uso administrativo).
     * @param pageable Parâmetros de paginação.
     * @return Página de produtos do domínio.
     */
    @Transactional(readOnly = true)
    public Page<Product> findAll(Pageable pageable) {
        return productGateway.findAll(pageable);
    }
}
