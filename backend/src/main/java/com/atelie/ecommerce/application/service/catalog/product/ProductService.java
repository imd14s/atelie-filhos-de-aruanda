package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.catalog.event.ProductSavedEvent;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantRepository;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import com.atelie.ecommerce.infrastructure.persistence.integration.entity.MarketplaceIntegrationEntity;
import com.atelie.ecommerce.infrastructure.persistence.integration.repository.MarketplaceIntegrationRepository;
import com.atelie.ecommerce.infrastructure.service.media.CloudinaryService;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemRepository;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.ServiceProviderJpaRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderItemRepository;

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
import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductVariantRepository variantRepository;
    private final GtinGeneratorService gtinGenerator;
    private final ServiceProviderJpaRepository providerRepository;
    private final DynamicConfigService configService;
    private final ApplicationEventPublisher eventPublisher;
    private final MarketplaceIntegrationFactory marketplaceFactory;
    private final MarketplaceIntegrationRepository marketplaceRepository;
    private final GeminiIntegrationService geminiIntegrationService;
    private final CloudinaryService cloudinaryService;
    private final InventoryService inventoryService;
    private final OrderItemRepository orderItemRepository;
    private final CartItemRepository cartItemRepository;



    @Cacheable(value = "products", key = "#id")
    @Transactional(readOnly = true)
    public ProductEntity findById(UUID id) {
        return productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("Product not found with ID: " + id));
    }

    @CacheEvict(value = "products", key = "#product.id")
    @Transactional
    public ProductEntity saveProduct(ProductEntity product, UUID categoryId, List<ProductVariantEntity> variants,
            MultipartFile[] images) {

        Map<String, String> cidMap = uploadAndMapImages(images);

        CategoryEntity category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Categoria com ID " + categoryId + " não foi encontrada"));
        product.setCategory(category);

        boolean isNew = product.getId() == null;
        if (isNew)
            product.setId(UUID.randomUUID());

        sanitizeAndMapEntityImages(product, variants, cidMap);
        handleMarketplaces(product);

        // REMOVIDO: validação de estoque pai (agora é calculado das variantes)

        ProductEntity saved = productRepository.save(product);
        
        // Validar SKUs antes de continuar
        // Pre-check slug uniqueness
        if (productRepository.existsBySlug(saved.getSlug())) {
            // Se for novo, não pode existir. Se for update, handled in updateProduct.
            // Aqui saved.getSlug() já foi gerado no PrePersist? 
            // Não, o repository.save ainda não aconteceu.
        }

        validateVariantsSku(variants);

        saveOrUpdateVariants(saved, variants, isNew);

        // Sincroniza imagens e grava log inicial se necessário
        syncImagesFromVariants(saved);
        
        // Final check for slug uniqueness if it was manually set
        if (saved.getSlug() != null && productRepository.existsBySlug(saved.getSlug())) {
             // Generate unique slug fallback
             String suffix = UUID.randomUUID().toString().substring(0, 4);
             saved.setSlug(saved.getSlug() + "-" + suffix);
        }

        productRepository.save(saved);

        eventPublisher.publishEvent(new ProductSavedEvent(saved.getId(), isNew));
        syncMarketplaces(saved);

        return saved;
    }

    @CacheEvict(value = "products", key = "#id")
    @Transactional
    public ProductEntity updateProduct(UUID id, ProductEntity details, List<ProductVariantEntity> variants,
            MultipartFile[] images) {
        // Usa LOCK PESSIMISTA para evitar condições de corrida no estoque
        ProductEntity existing = productRepository.findByIdWithLock(id)
                .orElseThrow(() -> new NotFoundException("Produto não encontrado: " + id));

        // REMOVIDO: oldStock legado
        Set<String> oldUrls = collectAllImageUrls(existing);
        Set<ServiceProviderEntity> oldMarketplaces = new HashSet<>(existing.getMarketplaces());

        Map<String, String> cidMap = uploadAndMapImages(images);
        sanitizeAndMapEntityImages(details, variants, cidMap);

        existing.setName(details.getName());
        existing.setDescription(details.getDescription());
        existing.setPrice(details.getPrice());
        existing.setWeight(details.getWeight());
        existing.setHeight(details.getHeight());
        existing.setWidth(details.getWidth());
        existing.setLength(details.getLength());
        existing.setImages(details.getImages());

        if (details.getCategoryId() != null) {
            CategoryEntity category = categoryRepository.findById(details.getCategoryId())
                    .orElseThrow(() -> new NotFoundException("Categoria não encontrada: " + details.getCategoryId()));
            existing.setCategory(category);
        }

        if (details.getMarketplaceIds() != null) {
            Set<ServiceProviderEntity> providers = new HashSet<>(
                    providerRepository.findAllById(details.getMarketplaceIds()));
            existing.setMarketplaces(providers);
        }

        if (variants != null) {
            validateVariantsSku(variants);
            updateVariants(existing, variants);
        }
        // REMOVIDO: sincronização de estoque manual
        syncImagesFromVariants(existing);

        Set<String> newUrls = collectAllImageUrls(existing);
        oldUrls.stream()
                .filter(url -> !newUrls.contains(url))
                .forEach(this::deleteImageFromCloudinary);

        existing.setUpdatedAt(LocalDateTime.now());
        ProductEntity saved = productRepository.save(existing);

        // Auditoria unificada via InventoryService se não houver variantes (LEGADO - agora toda ação é por variante)

        eventPublisher.publishEvent(new ProductSavedEvent(saved.getId(), false));
        handleRemovedMarketplaces(oldMarketplaces, saved);
        syncMarketplaces(saved);

        return saved;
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
        if (product.getImageUrl() != null) {
            product.setImageUrl(replaceCid(product.getImageUrl(), cidMap));
            if (product.getImageUrl().startsWith("blob:") || product.getImageUrl().startsWith("data:")) {
                product.setImageUrl(null);
            }
        }

        if (product.getImages() != null) {
            product.setImages(sanitizeUrlList(product.getImages(), cidMap));
        }

        if (variants != null) {
            for (ProductVariantEntity v : variants) {
                if (v.getImageUrl() != null) {
                    v.setImageUrl(replaceCid(v.getImageUrl(), cidMap));
                    if (v.getImageUrl().startsWith("blob:") || v.getImageUrl().startsWith("data:")) {
                        v.setImageUrl(null);
                    }
                }
                if (v.getImages() != null) {
                    v.setImages(sanitizeUrlList(v.getImages(), cidMap));
                }
            }
        }
    }

    private Set<String> sanitizeUrlList(Set<String> urls, Map<String, String> cidMap) {
        return urls.stream()
                .filter(url -> !url.startsWith("blob:") && !url.startsWith("data:"))
                .map(url -> replaceCid(url, cidMap))
                .filter(url -> !url.startsWith("cid:"))
                .collect(Collectors.toCollection(LinkedHashSet::new));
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
        if (p.getImages() != null)
            urls.addAll(p.getImages());
        if (p.getVariants() != null) {
            for (var v : p.getVariants()) {
                if (v.getImageUrl() != null)
                    urls.add(v.getImageUrl());
                if (v.getImages() != null)
                    urls.addAll(v.getImages());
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

    private void saveOrUpdateVariants(ProductEntity saved, List<ProductVariantEntity> variants, boolean isNew) {
        if (variants != null && !variants.isEmpty()) {
            if (saved.getVariants() == null) {
                saved.setVariants(new LinkedHashSet<>());
            } else {
                saved.getVariants().clear();
            }

            for (ProductVariantEntity variant : variants) {
                variant.setProduct(saved);
                if (variant.getSku() == null || variant.getSku().isBlank()) {
                    variant.setSku("SKU-" + saved.getId().toString().substring(0, 8).toUpperCase() + "-"
                            + UUID.randomUUID().toString().substring(0, 4));
                }
                if (variant.getGtin() == null) {
                    variant.setGtin(gtinGenerator.generateInternalEan13());
                }
                if (variant.getPrice() == null || variant.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                    variant.setPrice(saved.getPrice());
                }
                if (variant.getStockQuantity() == null)
                    variant.setStockQuantity(0);
                if (variant.getStockQuantity() < 0)
                    throw new com.atelie.ecommerce.api.common.exception.BusinessException("Estoque de variante negativo");

                saved.getVariants().add(variant);
                variantRepository.save(variant);
            }
        } else if (isNew) {
            createDefaultVariant(saved);
        }
    }

    private void createDefaultVariant(ProductEntity product) {
        ProductVariantEntity defaultVariant = new ProductVariantEntity(
                product,
                "SKU-" + product.getId().toString().substring(0, 8).toUpperCase(),
                gtinGenerator.generateInternalEan13(),
                null,
                0, // Estoque inicial sempre 0 em variante default nova
                "{\"default\": true}",
                true);
        variantRepository.save(defaultVariant);
    }

    @Transactional
    public ProductEntity saveProduct(ProductEntity product, UUID categoryId, List<ProductVariantEntity> variants) {
        return saveProduct(product, categoryId, variants, null);
    }

    @Transactional
    public ProductEntity saveProduct(ProductEntity product, UUID categoryId) {
        return saveProduct(product, categoryId, null);
    }

    @Transactional
    public ProductEntity updateProduct(UUID id, ProductEntity details, List<ProductVariantEntity> variants) {
        return updateProduct(id, details, variants, null);
    }

    @Transactional
    public ProductEntity updateProduct(UUID id, ProductEntity details) {
        return updateProduct(id, details, null);
    }

    @CacheEvict(value = "products", key = "#id")
    @Transactional
    public void deleteProduct(UUID id) {
        ProductEntity product = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("Produto não encontrado com ID: " + id));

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
                variantRepository.save(v);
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
        ProductEntity product = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("Produto não encontrado: " + id));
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

                existingVariant.setSku(v.getSku());
                existingVariant.setPrice(
                        (v.getPrice() == null || v.getPrice().compareTo(BigDecimal.ZERO) <= 0) ? existing.getPrice()
                                : v.getPrice());
                existingVariant.setStockQuantity(newVStock);
                existingVariant.setAttributesJson(v.getAttributesJson());
                existingVariant.setImageUrl(v.getImageUrl());
                existingVariant.setOriginalPrice(v.getOriginalPrice());
                if (v.getImages() != null)
                    existingVariant.setImages(new LinkedHashSet<>(v.getImages()));
                existingVariant.setActive(v.getActive());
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
                v.setCreatedAt(LocalDateTime.now());
                v.setUpdatedAt(LocalDateTime.now());
                if (v.getStockQuantity() == null)
                    v.setStockQuantity(0);
                if (v.getActive() == null)
                    v.setActive(true);
                if (v.getSku() == null || v.getSku().isBlank()) {
                    v.setSku("SKU-" + existing.getId().toString().substring(0, 8).toUpperCase() + "-"
                            + UUID.randomUUID().toString().substring(0, 4));
                }
                if (v.getGtin() == null)
                    v.setGtin(gtinGenerator.generateInternalEan13());
                if (v.getPrice() == null || v.getPrice().compareTo(BigDecimal.ZERO) <= 0)
                    v.setPrice(existing.getPrice());
                
                // Persiste antes de chamar o inventoryService
                variantRepository.save(v);
                toAdd.add(v);

                inventoryService.addMovement(v.getId(), MovementType.IN, v.getStockQuantity(), "Nova variante adicionada", "ProductService");
            }
        }


        // Surgical update: Remove orphans, update existing, add new
        existing.getVariants().removeIf(v -> !toKeep.contains(v));
        // toKeep entities are already in the set (managed), but we ensure they are all there
        existing.getVariants().addAll(toKeep); 
        existing.getVariants().addAll(toAdd);
    }

    @Transactional
    public void toggleAlert(UUID id) {
        ProductEntity product = findById(id);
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
    public Page<ProductEntity> getAllActiveProducts(Pageable pageable) {
        return productRepository.findByActiveTrueAndDeletedFalse(pageable);
    }

    @Transactional(readOnly = true)
    public Page<ProductEntity> searchProducts(String query, Pageable pageable) {
        // Full-text search com stemming pt-BR (velas → vela, ervas → erva)
        Page<ProductEntity> results = productRepository.fullTextSearch(query, pageable);
        // Fallback: busca parcial por substring caso o full-text não retorne resultados
        if (results.isEmpty()) {
            results = productRepository.findByNameContainingIgnoreCaseAndDeletedFalse(query, pageable);
        }
        return results;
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
            // Sincronização de Capas: Produto pai usa imagem da primeira variante se não
            // tiver imagens próprias
            if ((product.getImages() == null || product.getImages().isEmpty())
                    && (product.getImageUrl() == null || product.getImageUrl().isEmpty())) {
                product.getVariants().stream()
                        .filter(v -> v.getActive() != null && v.getActive() && v.getImageUrl() != null && !v.getImageUrl().isBlank())
                        .findFirst()
                        .ifPresent(v -> {
                            String url = v.getImageUrl();
                            product.setImageUrl(url);
                            product.setImages(new LinkedHashSet<>(java.util.Collections.singletonList(url)));
                        });
            }
        }
    }

    private void validateVariantsSku(List<ProductVariantEntity> variants) {
        if (variants == null) return;
        for (ProductVariantEntity v : variants) {
            if (v.getSku() != null && !v.getSku().isBlank()) {
                boolean exists = (v.getId() == null) 
                    ? variantRepository.existsBySku(v.getSku())
                    : variantRepository.existsBySkuAndIdNot(v.getSku(), v.getId());
                
                if (exists) {
                    throw new com.atelie.ecommerce.api.common.exception.BusinessException("Já existe um produto com o SKU: " + v.getSku());
                }
            }
        }
    }
}
