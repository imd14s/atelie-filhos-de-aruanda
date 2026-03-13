package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.catalog.event.ProductSavedEvent;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import com.atelie.ecommerce.infrastructure.persistence.integration.entity.MarketplaceIntegrationEntity;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.JpaMarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Collection;
import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final JpaProductRepository productRepository;
    private final JpaCategoryRepository categoryRepository;
    private final JpaProductVariantRepository variantRepository;
    private final GtinGeneratorService gtinGenerator;
    private final JpaServiceProviderRepository providerRepository;
    private final DynamicConfigService configService;
    private final ApplicationEventPublisher eventPublisher;
    private final MarketplaceIntegrationFactory marketplaceFactory;
    private final JpaMarketplaceIntegrationRepository marketplaceRepository;
    private final GeminiIntegrationService geminiIntegrationService;
    private final CloudinaryService cloudinaryService;
    private final InventoryService inventoryService;
    private final JpaOrderItemRepository orderItemRepository;
    private final JpaCartItemRepository cartItemRepository;



    @Cacheable(value = "products", key = "#id")
    @Transactional(readOnly = true)
    public com.atelie.ecommerce.domain.catalog.model.Product findById(UUID id) {
        return productRepository.findByIdAndDeletedFalse(id)
                .map(this::mapToDomain)
                .orElseThrow(() -> new NotFoundException("Product not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public com.atelie.ecommerce.domain.catalog.model.Product findBySlug(String slug) {
        return productRepository.findBySlugAndDeletedFalse(slug)
                .map(this::mapToDomain)
                .orElseThrow(() -> new NotFoundException("Product not found with slug: " + slug));
    }

    public com.atelie.ecommerce.domain.catalog.model.Product mapToDomain(ProductEntity entity) {
        if (entity == null) return null;
        
        return com.atelie.ecommerce.domain.catalog.model.Product.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .slug(entity.getSlug())
                .price(entity.getPrice())
                .originalPrice(entity.getOriginalPrice())
                .imageUrl(entity.getImageUrl())
                .stockQuantity(entity.getStockQuantity())
                .discountPercentage(entity.getDiscountPercentage())
                .categoryId(entity.getCategoryId())
                .active(entity.getActive())
                .deleted(entity.getDeleted())
                .alertEnabled(entity.getAlertEnabled())
                .parentVariantId(entity.getParentVariantId())
                .images(entity.getImages() != null ? new ArrayList<>(entity.getImages()) : new ArrayList<>())
                .marketplaceIds(entity.getMarketplaceIds() != null ? new ArrayList<>(entity.getMarketplaceIds()) : new ArrayList<>())
                .weight(entity.getWeight())
                .height(entity.getHeight())
                .width(entity.getWidth())
                .length(entity.getLength())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .variants(entity.getVariants() != null ? entity.getVariants().stream().map(this::mapVariantToDomain).collect(Collectors.toList()) : new ArrayList<>())
                .build();
    }

    private com.atelie.ecommerce.domain.catalog.model.ProductVariant mapVariantToDomain(ProductVariantEntity entity) {
        if (entity == null) return null;
        
        return com.atelie.ecommerce.domain.catalog.model.ProductVariant.builder()
                .id(entity.getId())
                .productId(entity.getProduct() != null ? entity.getProduct().getId() : null)
                .sku(entity.getSku())
                .gtin(entity.getGtin())
                .name(entity.getName())
                .description(entity.getDescription())
                .price(entity.getPrice())
                .originalPrice(entity.getOriginalPrice())
                .stockQuantity(entity.getStockQuantity())
                .color(entity.getColor())
                .size(entity.getSize())
                .active(entity.getActive())
                .imageUrl(entity.getImageUrl())
                .images(entity.getImages() != null ? new ArrayList<>(entity.getImages()) : new ArrayList<>())
                .isMain(entity.getIsMain())
                .weight(entity.getWeight())
                .height(entity.getHeight())
                .width(entity.getWidth())
                .length(entity.getLength())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    @CacheEvict(value = "products", allEntries = true)
    @Transactional
    public com.atelie.ecommerce.domain.catalog.model.Product saveProduct(com.atelie.ecommerce.domain.catalog.model.Product product,
            MultipartFile[] images) {

        Map<String, String> cidMap = uploadAndMapImages(images);

        ProductEntity entity = product.getId() != null ? 
            productRepository.findById(product.getId()).orElse(new ProductEntity()) : new ProductEntity();
        
        boolean isNew = entity.getId() == null;
        if (isNew) {
            entity.setId(product.getId() != null ? product.getId() : UUID.randomUUID());
            entity.setCreatedAt(LocalDateTime.now());
        }
        entity.setUpdatedAt(LocalDateTime.now());

        // Mapear campos do domínio para entidade
        mapToEntity(product, entity);

        if (product.getCategoryId() != null) {
            CategoryEntity category = categoryRepository.findById(product.getCategoryId())
                    .orElseThrow(() -> new NotFoundException("Categoria com ID " + product.getCategoryId() + " não foi encontrada"));
            entity.setCategory(category);
        }

        // Validação de SKUs (Acontece ANTES para garantir integridade)
        if (product.getVariants() != null) {
            validateVariantsSku(product.getVariants().stream()
                .map(v -> {
                    ProductVariantEntity ve = new ProductVariantEntity();
                    mapVariantToEntity(v, ve);
                    return ve;
                }).collect(Collectors.toList()));
        }

        if (product.getVariants() != null && !product.getVariants().isEmpty()) {
            if (entity.getVariants() == null) {
                entity.setVariants(new LinkedHashSet<>());
            } else {
                entity.getVariants().clear();
            }

            List<ProductVariantEntity> variantEntities = product.getVariants().stream()
                .map(v -> {
                    ProductVariantEntity ve = new ProductVariantEntity();
                    mapVariantToEntity(v, ve);
                    ve.setProduct(entity);
                    return ve;
                }).collect(Collectors.toList());
            
            entity.getVariants().addAll(variantEntities);
        }

        // Processar variantes com herança e gerar SKUs se necessário
        prepareVariantsWithInheritance(entity, entity.getVariants() != null ? new ArrayList<>(entity.getVariants()) : null, isNew);

        // AGORA podemos mapear as imagens, pois as variantes já possuem a referência do produto pai
        sanitizeAndMapEntityImages(entity, entity.getVariants() != null ? new ArrayList<>(entity.getVariants()) : null, cidMap);
        handleMarketplaces(entity);

        // Ajustar slug se necessário (Garantir que esteja gerado antes da verificação)
        if (entity.getSlug() == null || entity.getSlug().isEmpty()) {
            entity.generateSlug();
        }

        if (entity.getSlug() != null && productRepository.existsBySlug(entity.getSlug()) && isNew) {
            log.info("Slug duplicado detectado para '{}': {}. Adicionando sufixo.", entity.getName(), entity.getSlug());
            String suffix = UUID.randomUUID().toString().substring(0, 4);
            entity.setSlug(entity.getSlug() + "-" + suffix);
        }

        // Sincroniza imagens das variantes para o pai se o pai estiver vazio
        syncImagesFromVariants(entity);

        ProductEntity saved = productRepository.save(entity);
        if (saved == null) saved = entity; // Fallback para mocks de teste que retornam null

        eventPublisher.publishEvent(new ProductSavedEvent(saved.getId(), isNew));
        syncMarketplaces(saved);

        return mapToDomain(saved);
    }

    @CacheEvict(value = "products", allEntries = true)
    @Transactional
    public com.atelie.ecommerce.domain.catalog.model.Product updateProduct(UUID id, com.atelie.ecommerce.domain.catalog.model.Product product,
            MultipartFile[] images) {
        
        ProductEntity existing = productRepository.findByIdWithLock(id)
                .orElseThrow(() -> new NotFoundException("Produto não encontrado: " + id));

        Set<String> oldUrls = collectAllImageUrls(existing);
        Set<ServiceProviderEntity> oldMarketplaces = new HashSet<>(existing.getMarketplaces());

        Map<String, String> cidMap = uploadAndMapImages(images);
        
        // Mapear campos do domínio para entidade existente
        mapToEntity(product, existing);

        if (product.getCategoryId() != null) {
            CategoryEntity category = categoryRepository.findById(product.getCategoryId())
                    .orElseThrow(() -> new NotFoundException("Categoria não encontrada: " + product.getCategoryId()));
            existing.setCategory(category);
        }

        if (product.getMarketplaceIds() != null) {
            Set<ServiceProviderEntity> providers = new HashSet<>(
                    providerRepository.findAllById(product.getMarketplaceIds()));
            existing.setMarketplaces(providers);
        }

        if (product.getVariants() != null) {
            List<ProductVariantEntity> variantEntities = product.getVariants().stream()
                .map(v -> {
                    ProductVariantEntity ve = new ProductVariantEntity();
                    mapVariantToEntity(v, ve);
                    return ve;
                }).collect(Collectors.toList());
            
            updateVariants(existing, variantEntities);
            // Validação de SKUs (Acontece DEPOIS do update/geração)
            validateVariantsSku(existing.getVariants() != null ? new ArrayList<>(existing.getVariants()) : null);
        }

        // Mover para DEPOIS do updateVariants para processar mídias das novas variantes corretamente
        sanitizeAndMapEntityImages(existing, existing.getVariants() != null ? new ArrayList<>(existing.getVariants()) : null, cidMap);

        syncImagesFromVariants(existing);

        Set<String> newUrls = collectAllImageUrls(existing);
        oldUrls.stream()
                .filter(url -> !newUrls.contains(url))
                .forEach(this::deleteImageFromCloudinary);

        existing.setUpdatedAt(LocalDateTime.now());
        ProductEntity saved = productRepository.save(existing);

        eventPublisher.publishEvent(new ProductSavedEvent(saved.getId(), false));
        handleRemovedMarketplaces(oldMarketplaces, saved);
        syncMarketplaces(saved);

        return mapToDomain(saved);
    }

    private void mapToEntity(com.atelie.ecommerce.domain.catalog.model.Product domain, ProductEntity entity) {
        entity.setName(domain.getName());
        entity.setDescription(domain.getDescription());
        entity.setPrice(domain.getPrice());
        entity.setOriginalPrice(domain.getOriginalPrice());
        entity.setSlug(domain.getSlug());
        entity.setActive(domain.getActive() != null ? domain.getActive() : (entity.getActive() != null ? entity.getActive() : true));
        entity.setDeleted(domain.getDeleted() != null ? domain.getDeleted() : (entity.getDeleted() != null ? entity.getDeleted() : false));
        entity.setAlertEnabled(domain.getAlertEnabled() != null ? domain.getAlertEnabled() : (entity.getAlertEnabled() != null ? entity.getAlertEnabled() : false));
        entity.setWeight(domain.getWeight());
        entity.setHeight(domain.getHeight());
        entity.setWidth(domain.getWidth());
        entity.setLength(domain.getLength());
        entity.setMarketplaceIds(domain.getMarketplaceIds() != null ? new ArrayList<>(domain.getMarketplaceIds()) : new ArrayList<>());
        if (domain.getImages() != null) {
            entity.setImages(new LinkedHashSet<>(domain.getImages()));
        }
        if (domain.getImageUrl() != null) {
            entity.setImageUrl(domain.getImageUrl());
        }
        entity.setParentVariantId(domain.getParentVariantId());
    }

    private void mapVariantToEntity(com.atelie.ecommerce.domain.catalog.model.ProductVariant domain, ProductVariantEntity entity) {
        entity.setId(domain.getId());
        entity.setSku(domain.getSku());
        entity.setGtin(domain.getGtin());
        entity.setName(domain.getName());
        entity.setDescription(domain.getDescription());
        entity.setPrice(domain.getPrice());
        entity.setOriginalPrice(domain.getOriginalPrice());
        entity.setStockQuantity(domain.getStockQuantity());
        entity.setColor(domain.getColor());
        entity.setSize(domain.getSize());
        entity.setLength(domain.getLength());
        entity.setIsMain(domain.getIsMain() != null ? domain.getIsMain() : (entity.getIsMain() != null ? entity.getIsMain() : false));
        entity.setActive(domain.getActive() != null ? domain.getActive() : (entity.getActive() != null ? entity.getActive() : true));
        
        if (domain.getImages() != null) {
            entity.setImages(new LinkedHashSet<>(domain.getImages()));
        }
        if (domain.getImageUrl() != null) {
            entity.setImageUrl(domain.getImageUrl());
        }
    }

    private void handleRemovedMarketplaces(Set<ServiceProviderEntity> oldMarketplaces, ProductEntity currentProduct) {
        if (oldMarketplaces == null || currentProduct.getMarketplaces() == null) {
            return;
        }

        Set<String> currentProviderCodes = currentProduct.getMarketplaces().stream()
                .map(p -> p.getCode().toLowerCase())
                .collect(Collectors.toSet());

        for (ServiceProviderEntity oldProvider : oldMarketplaces) {
            if (!currentProviderCodes.contains(oldProvider.getCode().toLowerCase())) {
                log.info("Desativando produto {} no canal removido: {}", currentProduct.getId(), oldProvider.getCode());
                try {
                    List<MarketplaceIntegrationEntity> integrations = marketplaceRepository
                            .findAllByProvider(oldProvider.getCode().toLowerCase());
                    for (MarketplaceIntegrationEntity integration : integrations) {
                        if (integration.isActive()) {
                            marketplaceFactory.getAdapter(integration.getProvider())
                                    .ifPresent(adapter -> adapter.removeProduct(currentProduct, integration));
                        }
                    }
                } catch (Exception e) {
                    log.error("Erro ao remover produto do canal remoto {}", oldProvider.getCode(), e);
                }
            }
        }
    }

    private Map<String, String> uploadAndMapImages(MultipartFile[] images) {
        Map<String, String> cidMap = new HashMap<>();
        if (images != null) {
            for (MultipartFile img : images) {
                if (!img.isEmpty()) {
                    String cid = img.getOriginalFilename();
                    if (cid != null && !cidMap.containsKey(cid)) {
                        String url = cloudinaryService.upload(img);
                        cidMap.put(cid, url);
                    } else if (cid != null) {
                        log.warn("CID duplicado detectado na requisição: {}. Ignorando upload redundante.", cid);
                    }
                }
            }
        }
        return cidMap;
    }

    private void sanitizeAndMapEntityImages(ProductEntity product, List<ProductVariantEntity> variants,
            Map<String, String> cidMap) {
        
        // Sincronizar media do Produto Pai
        syncMedia(product, product.getImages(), product.getImageUrl(), cidMap);

        if (variants != null) {
            for (ProductVariantEntity v : variants) {
                syncMedia(v, v.getImages(), v.getImageUrl(), cidMap);
            }
        }
    }

    private void syncMedia(Object target, Collection<String> images, String mainImageUrl, Map<String, String> cidMap) {
        Set<com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity> mediaSet;
        ProductEntity product = null;
        ProductVariantEntity variant = null;

        if (target instanceof ProductEntity p) {
            mediaSet = p.getMedia();
            product = p;
        } else if (target instanceof ProductVariantEntity v) {
            mediaSet = v.getMedia();
            variant = v;
            product = v.getProduct();
        } else {
            return;
        }

        if (images == null) return;

        Set<String> processedUrls = images.stream()
                .filter(url -> !url.startsWith("blob:") && !url.startsWith("data:"))
                .map(url -> replaceCid(url, cidMap))
                .filter(url -> !url.startsWith("cid:"))
                .collect(Collectors.toCollection(() -> new LinkedHashSet<String>()));

        // Remover mídias expiradas
        mediaSet.removeIf(m -> !processedUrls.contains(m.getUrl()));

        // Adicionar ou atualizar mídias
        int order = 0;
        String resolvedMainUrl = replaceCid(mainImageUrl, cidMap);
        
        for (String url : processedUrls) {
            final String finalUrl = url;
            var mediaEntity = mediaSet.stream()
                    .filter(m -> m.getUrl().equals(finalUrl))
                    .findFirst()
                    .orElseGet(() -> {
                        var m = com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity.builder()
                                .url(finalUrl)
                                .product(target instanceof ProductEntity p ? p : ((ProductVariantEntity)target).getProduct())
                                .variant(target instanceof ProductVariantEntity v ? v : null)
                                .build();
                        mediaSet.add(m);
                        return m;
                    });

            mediaEntity.setSortOrder(order++);
            
            // Determinar tipo
            String lowerUrl = url.toLowerCase();
            boolean isVideo = lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".webm") || lowerUrl.endsWith(".mov");
            mediaEntity.setType(isVideo ? "VIDEO" : "IMAGE");

            // Regra: Video NÃO pode ser capa. Apenas marca como cover se for a URL resolvida.
            boolean isMatch = url != null && resolvedMainUrl != null && url.trim().equalsIgnoreCase(resolvedMainUrl.trim());
            if (isMatch && !isVideo) {
                mediaEntity.setIsCover(true);
            } else {
                mediaEntity.setIsCover(false);
            }
        }
        
        // Garantir unicidade de capa: Se nenhuma for capa mas houver imagens, a primeira vira capa
        boolean hasCover = mediaSet.stream().anyMatch(m -> Boolean.TRUE.equals(m.getIsCover()));
        if (!hasCover && !processedUrls.isEmpty()) {
            mediaSet.stream()
                .filter(m -> "IMAGE".equals(m.getType()))
                .findFirst()
                .ifPresent(m -> m.setIsCover(true));
        }

        // Se houver mais de uma (segurança extra), mantém apenas a primeira
        long coverCount = mediaSet.stream().filter(m -> m.getIsCover() != null && m.getIsCover()).count();
        if (coverCount > 1) {
            boolean foundFirst = false;
            for (var m : mediaSet) {
                if (Boolean.TRUE.equals(m.getIsCover())) {
                    if (foundFirst) m.setIsCover(false);
                    else foundFirst = true;
                }
            }
        }
    }

    private String replaceCid(String url, Map<String, String> cidMap) {
        if (url != null && url.startsWith("cid:")) {
            String cid = url.substring(4);
            return cidMap.getOrDefault(cid, url);
        }
        return url;
    }

    private Set<String> collectAllImageUrls(ProductEntity p) {
        Set<String> urls = new HashSet<>();
        if (p.getMedia() != null) {
            p.getMedia().forEach(m -> urls.add(m.getUrl()));
        }
        if (p.getVariants() != null) {
            for (var v : p.getVariants()) {
                if (v.getMedia() != null) {
                    v.getMedia().forEach(m -> urls.add(m.getUrl()));
                }
            }
        }
        return urls;
    }

    private void handleMarketplaces(ProductEntity product) {
        if (product.getMarketplaceIds() != null && !product.getMarketplaceIds().isEmpty()) {
            Set<ServiceProviderEntity> providers = new HashSet<>(
                    providerRepository.findAllById(product.getMarketplaceIds()));
            product.setMarketplaces(providers);
        } else {
            providerRepository.findByCode("LOJA_VIRTUAL").ifPresent(provider -> {
                product.setMarketplaces(Collections.singleton(provider));
            });
        }
    }

    /**
     * Prepara as variantes aplicando a lógica de herança:
     * A primeira variante é a base. Se as seguintes tiverem campos vazios, herdam dela.
     */
    /**
     * Prepara as variantes para persistência.
     * SKU é auto-gerado se estiver vazio para garantir integridade.
     */
    private void prepareVariantsWithInheritance(ProductEntity product, List<ProductVariantEntity> variants, boolean isNew) {
        if (variants == null || variants.isEmpty()) {
            if (isNew) createDefaultVariant(product);
            return;
        }

        if (product.getVariants() == null) {
            product.setVariants(new LinkedHashSet<>());
        } else if (isNew) {
            product.getVariants().clear();
        }

        for (int i = 0; i < variants.size(); i++) {
            ProductVariantEntity v = variants.get(i);
            v.setProduct(product);

            if (v.getId() == null) v.setId(UUID.randomUUID());

            // Regra SKU: Se vazio, gera automático (necessário para integridade de BD)
            if (v.getSku() == null || v.getSku().isBlank()) {
                v.setSku("SKU-" + product.getId().toString().substring(0, 8).toUpperCase() + "-" + (i + 1) + "-" 
                        + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
            }

            // Fallbacks de segurança mínimos (Nome e Descrição do Produto se a variante for nova e estiver zerada)
            // Mas seguindo a regra de "Certeza Absoluta", garantimos que apenas os dados enviados sejam usados.
            if (v.getName() == null || v.getName().isBlank()) v.setName(product.getName());
            if (v.getDescription() == null || v.getDescription().isBlank()) v.setDescription(product.getDescription());
            
            if (v.getPrice() == null || v.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                v.setPrice(product.getPrice());
            }
            
            if (v.getStockQuantity() == null) v.setStockQuantity(0);
            if (v.getGtin() == null) v.setGtin(gtinGenerator.generateInternalEan13());
            if (v.getActive() == null) v.setActive(true);

            // IMPORTANTE: Imagens agora são persistidas exatamente como enviadas.
            // O fallback para a imagem do produto pai só ocorre se a variante chegar sem NENHUMA imagem.
            if ((v.getImageUrl() == null || v.getImageUrl().isBlank()) && (v.getImages() == null || v.getImages().isEmpty())) {
                v.setImageUrl(product.getImageUrl());
                if (product.getImages() != null) {
                    v.setImages(new LinkedHashSet<>(product.getImages()));
                }
            }

            product.getVariants().add(v);
        }
    }

    private void createDefaultVariant(ProductEntity product) {
        ProductVariantEntity defaultVariant = new ProductVariantEntity(
                product,
                "SKU-" + product.getId().toString().substring(0, 8).toUpperCase(),
                gtinGenerator.generateInternalEan13(),
                product.getPrice(),
                0, // Estoque inicial sempre 0 em variante default nova
                null, // color
                null, // size
                true);

        defaultVariant.setImageUrl(product.getImageUrl());
        if (product.getImages() != null) {
            defaultVariant.setImages(new LinkedHashSet<>(product.getImages()));
        }

        if (product.getVariants() == null) {
            product.setVariants(new LinkedHashSet<>());
        }
        product.getVariants().add(defaultVariant);
    }

    private ProductEntity findEntityById(UUID id) {
        return productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("Produto não encontrado com ID: " + id));
    }

    @Transactional
    public com.atelie.ecommerce.domain.catalog.model.Product saveProduct(com.atelie.ecommerce.domain.catalog.model.Product product) {
        return saveProduct(product, null);
    }

    @Transactional
    public com.atelie.ecommerce.domain.catalog.model.Product updateProduct(UUID id, com.atelie.ecommerce.domain.catalog.model.Product product) {
        return updateProduct(id, product, null);
    }

    @CacheEvict(value = "products", key = "#id")
    @Transactional
    public void deleteProduct(UUID id) {
        ProductEntity product = findEntityById(id);

        // SOFT DELETE: Apenas marcamos como deletado e desativamos.
        // Isso preserva a integridade referencial para pedidos antigos e contabilidade.
        product.setDeleted(true);
        product.setActive(false);

        // LIBERAR SKU E SLUG: Renomear para permitir reuso
        String timestamp = String.valueOf(System.currentTimeMillis());
        product.setSlug("__DELETED__" + timestamp + "__" + product.getSlug());
        
        if (product.getVariants() != null) {
            for (ProductVariantEntity v : product.getVariants()) {
                v.setSku("__DEL__" + timestamp + "__" + v.getSku());
            }
        }
        
        // Opcional: Limpar itens do carrinho, pois o produto não está mais disponível
        cartItemRepository.deleteByProductId(id);

        productRepository.save(product);
        log.info("Produto {} marcado como deletado (Soft Delete)", id);
    }

    @CacheEvict(value = "products", key = "#id")
    @Transactional
    public void toggleProductActive(UUID id) {
        ProductEntity product = findEntityById(id);
        product.setActive(product.getActive() == null || !product.getActive());
        productRepository.save(product);
    }

    private void deleteImageFromCloudinary(String url) {
        String publicId = cloudinaryService.extractPublicId(url);
        if (publicId != null) {
            try {
                cloudinaryService.delete(publicId);
            } catch (Exception e) {
                log.error("Falha ao deletar imagem do Cloudinary: {}", publicId, e);
            }
        }
    }

    private void updateVariants(ProductEntity existing, List<ProductVariantEntity> newVariants) {
        if (existing.getVariants() == null) {
            existing.setVariants(new LinkedHashSet<>());
        }

        // Aplicar herança nas novas variantes recebidas antes de processar o merge
        applyInheritanceToVariants(existing, newVariants);

        Map<UUID, ProductVariantEntity> existingMap = existing.getVariants().stream()
                .filter(v -> v.getId() != null)
                .collect(Collectors.toMap(ProductVariantEntity::getId, v -> v, (v1, v2) -> v1));

        List<ProductVariantEntity> toKeep = new ArrayList<>();
        List<ProductVariantEntity> toAdd = new ArrayList<>();

        for (ProductVariantEntity v : newVariants) {
            if (v.getId() != null && existingMap.containsKey(v.getId())) {
                ProductVariantEntity existingVariant = existingMap.get(v.getId());

                int oldVStock = existingVariant.getStockQuantity() != null ? existingVariant.getStockQuantity() : 0;
                int newVStock = v.getStockQuantity() != null ? v.getStockQuantity() : 0;

                if (v.getSku() != null && !v.getSku().isBlank()) {
                    existingVariant.setSku(v.getSku());
                }
                existingVariant.setName(v.getName());
                existingVariant.setDescription(v.getDescription());
                existingVariant.setPrice(v.getPrice());
                existingVariant.setStockQuantity(newVStock);
                existingVariant.setColor(v.getColor());
                existingVariant.setSize(v.getSize());
                existingVariant.setImageUrl(v.getImageUrl());
                existingVariant.setOriginalPrice(v.getOriginalPrice());
                existingVariant.setWeight(v.getWeight());
                existingVariant.setHeight(v.getHeight());
                existingVariant.setWidth(v.getWidth());
                existingVariant.setLength(v.getLength());
                if (v.getImages() != null)
                    existingVariant.setImages(new LinkedHashSet<>(v.getImages()));
                existingVariant.setActive(v.getActive() != null ? v.getActive() : (existingVariant.getActive() != null ? existingVariant.getActive() : true));
                existingVariant.setIsMain(v.getIsMain() != null ? v.getIsMain() : (existingVariant.getIsMain() != null ? existingVariant.getIsMain() : false));
                existingVariant.setUpdatedAt(LocalDateTime.now());
                toKeep.add(existingVariant);

                if (oldVStock != newVStock) {
                    inventoryService.addMovement(v.getId(), 
                        newVStock > oldVStock ? MovementType.IN : MovementType.OUT,
                        Math.abs(newVStock - oldVStock), "Ajuste de variante manual", "ProductService");
                }
            } else {
                v.setProduct(existing);
                if (v.getId() == null)
                    v.setId(UUID.randomUUID());
                
                // Os campos já devem estar preenchidos via applyInheritanceToVariants
                
                // Removido save explícito para permitir cascade ALL via ProductEntity
                toAdd.add(v);

                inventoryService.addMovement(v.getId(), MovementType.IN, v.getStockQuantity(), "Nova variante adicionada", "ProductService");
            }
        }

        // Surgical update: Remove orphans, update existing, add new
        existing.getVariants().removeIf(v -> !toKeep.contains(v) && !toAdd.contains(v));
        existing.getVariants().addAll(toAdd);
    }

    private void applyInheritanceToVariants(ProductEntity product, List<ProductVariantEntity> variants) {
        if (variants == null || variants.isEmpty()) return;

        for (int i = 0; i < variants.size(); i++) {
            ProductVariantEntity v = variants.get(i);
            
            // SKU é gerado apenas para NOVAS variantes se estiver nulo
            if (v.getId() == null && (v.getSku() == null || v.getSku().isBlank())) {
                v.setSku("SKU-" + product.getId().toString().substring(0, 8).toUpperCase() + "-" + (i + 1) + "-" 
                    + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
            }

            // Se a variante chegar sem imagens, mantemos o que foi enviado (certeza absoluta).
            // Removida a herança implícita do pai para permitir que variantes fiquem sem imagem se desejado.
            // Mas por segurança de UI, se TUDO estiver nulo, usamos do produto.
            if ((v.getImageUrl() == null || v.getImageUrl().isBlank()) && (v.getImages() == null || v.getImages().isEmpty())) {
                v.setImageUrl(product.getImageUrl());
                if (product.getImages() != null) {
                    v.setImages(new LinkedHashSet<>(product.getImages()));
                }
            }
        }
    }

    @Transactional
    public void toggleAlert(UUID id) {
        ProductEntity product = findEntityById(id);
        boolean current = product.getAlertEnabled() != null ? product.getAlertEnabled() : false;
        product.setAlertEnabled(!current);
        productRepository.save(product);
    }

    public String generateDescription(String title, String imageUrl) {
        return geminiIntegrationService.generateProductInfo(title, imageUrl).get("description");
    }

    public Map<String, String> generateProductInfo(String title, String imageUrl) {
        return geminiIntegrationService.generateProductInfo(title, imageUrl);
    }

    @Transactional(readOnly = true)
    public Page<com.atelie.ecommerce.domain.catalog.model.Product> getAllActiveProducts(UUID categoryId, String marketplace, Pageable pageable) {
        Page<ProductEntity> results;
        if (categoryId != null && marketplace != null) {
            results = productRepository.findByMarketplaces_CodeAndCategory_IdAndActiveTrueAndDeletedFalse(marketplace, categoryId, pageable);
        } else if (categoryId != null) {
            results = productRepository.findByCategory_IdAndDeletedFalse(categoryId, pageable);
        } else if (marketplace != null) {
            results = productRepository.findByMarketplaces_CodeAndActiveTrueAndDeletedFalse(marketplace, pageable);
        } else {
            results = productRepository.findByActiveTrueAndDeletedFalse(pageable);
        }
        return results.map(this::mapToDomain);
    }

    @Transactional(readOnly = true)
    public Page<com.atelie.ecommerce.domain.catalog.model.Product> searchProducts(String query, Pageable pageable) {
        if (query == null || query.isBlank()) {
            return getAllActiveProducts(null, null, pageable);
        }

        // Full-text search com stemming pt-BR (velas → vela, ervas → erva)
        Page<ProductEntity> results = productRepository.fullTextSearch(query, pageable);
        
        // Fallback: busca parcial por substring caso o full-text não retorne resultados
        if (results == null || results.isEmpty()) {
            results = productRepository.findByNameContainingIgnoreCaseAndDeletedFalse(query, pageable);
        }
        
        return results != null ? results.map(this::mapToDomain) : Page.empty();
    }

    @Transactional
    public void updateImageUrl(UUID id, String imageUrl) {
        ProductEntity product = findEntityById(id);
        product.setImageUrl(imageUrl);
        productRepository.save(product);
        eventPublisher.publishEvent(new ProductSavedEvent(product.getId(), false));
    }

    private void syncMarketplaces(ProductEntity product) {
        if (product.getMarketplaces() == null)
            return;
        for (ServiceProviderEntity provider : product.getMarketplaces()) {
            try {
                List<MarketplaceIntegrationEntity> integrations = marketplaceRepository
                        .findAllByProvider(provider.getCode().toLowerCase());
                for (MarketplaceIntegrationEntity integration : integrations) {
                    if (integration.isActive()) {
                        marketplaceFactory.getAdapter(integration.getProvider())
                                .ifPresent(adapter -> adapter.exportProduct(product, integration));
                    }
                }
            } catch (Exception e) {
                log.error("Error syncing to marketplace {}", provider.getCode(), e);
            }
        }
    }

    private void syncImagesFromVariants(ProductEntity product) {
        if (product.getVariants() != null && !product.getVariants().isEmpty()) {
            // 1. Tenta encontrar a variante pai baseada no parentVariantId do produto
            ProductVariantEntity parentVariant = null;
            
            if (product.getParentVariantId() != null) {
                parentVariant = product.getVariants().stream()
                    .filter(v -> v.getId() != null && v.getId().equals(product.getParentVariantId()))
                    .findFirst()
                    .orElse(null);
            }

            // 2. Se não encontrou pelo ID, busca por qualquer variante marcada como isMain
            if (parentVariant == null) {
                parentVariant = product.getVariants().stream()
                    .filter(v -> Boolean.TRUE.equals(v.getIsMain()))
                    .findFirst()
                    .orElse(null);
            }

            // 3. Fallback final: Pega a primeira ativa ou simplesmente a primeira disponível
            if (parentVariant == null) {
                parentVariant = product.getVariants().stream()
                        .filter(v -> v.getActive() == null || v.getActive())
                        .findFirst()
                        .orElse(product.getVariants().iterator().next());
            }

            // 4. Garantir consistência: apenas UM isMain = true e atualizar parentVariantId
            final ProductVariantEntity finalParent = parentVariant;
            product.setParentVariantId(finalParent.getId());
            
            product.getVariants().forEach(v -> {
                boolean isThisMain = v == finalParent;
                // Só altera se necessário para evitar flags de "dirty" desnecessárias no JPA
                if (v.getIsMain() == null || v.getIsMain() != isThisMain) {
                    v.setIsMain(isThisMain);
                }
            });
            
            // Garantia extra: nenhuma outra variante pode ser main
            product.getVariants().stream()
                .filter(v -> v != finalParent)
                .forEach(v -> v.setIsMain(false));

            // Sincroniza dados do produto base com a variante pai
            product.setPrice(parentVariant.getPrice());
            product.setOriginalPrice(parentVariant.getOriginalPrice());
            
            // Sincroniza mídias do pai a partir do herdeiro principal
            product.getMedia().clear();
            if (parentVariant.getMedia() != null) {
                for (var m : parentVariant.getMedia()) {
                    product.getMedia().add(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity.builder()
                            .url(m.getUrl())
                            .type(m.getType() != null ? m.getType() : "IMAGE")
                            .isCover(m.getIsCover() != null ? m.getIsCover() : false)
                            .sortOrder(m.getSortOrder() != null ? m.getSortOrder() : 0)
                            .product(product)
                            .build());
                }
            }
            
            int totalStock = product.getVariants().stream()
                .mapToInt(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0)
                .sum();
            product.setStockQuantity(totalStock);
        }
    }

    private void validateVariantsSku(List<ProductVariantEntity> variants) {
        if (variants == null) return;
        
        Set<String> seenSkus = new HashSet<>();
        for (ProductVariantEntity v : variants) {
            String sku = v.getSku();
            if (sku == null || sku.isBlank()) continue;
            
            if (seenSkus.contains(sku)) {
                log.warn("Falha ao salvar produto: SKU duplicado detectado no payload: {}", sku);
                throw new com.atelie.ecommerce.api.common.exception.DuplicateResourceException("SKU duplicado detectado no envio: " + sku);
            }
            seenSkus.add(sku);
            
            boolean exists = (v.getId() == null) 
                ? variantRepository.existsBySku(sku)
                : variantRepository.existsBySkuAndIdNot(sku, v.getId());
                
            if (exists) {
                log.warn("Falha ao salvar produto: SKU já existe no banco de dados: {}", sku);
                throw new com.atelie.ecommerce.api.common.exception.DuplicateResourceException("Já existe um produto ou variante com este SKU: " + sku);
            }
        }
    }
}
