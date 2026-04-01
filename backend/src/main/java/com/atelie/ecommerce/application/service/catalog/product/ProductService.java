package com.atelie.ecommerce.application.service.catalog.product;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.common.exception.DuplicateResourceException;
import com.atelie.ecommerce.domain.catalog.event.ProductSavedEvent;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.application.integration.MarketplaceIntegrationFactory;
import com.atelie.ecommerce.application.service.ai.GeminiIntegrationService;
import com.atelie.ecommerce.application.service.analytics.AnalyticsService;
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
    private final AnalyticsService analyticsService;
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

    private record InventoryMovementRequest(UUID variantId, MovementType type, Integer quantity, String reason) {}



    @Cacheable(value = "products", key = "#id")
    @Transactional(readOnly = true)
    public com.atelie.ecommerce.domain.catalog.model.Product findById(UUID id) {
        return productRepository.findById(id)
                .map(this::mapToDomain)
                .or(() -> variantRepository.findById(id).map(v -> {
                    log.debug("ID {} não encontrado em produtos, mas encontrado em variantes. Retornando produto pai com variante ativa.", id);
                    var product = mapToDomain(v.getProduct());
                    if (product != null) {
                        product.setParentVariantId(v.getId());
                    }
                    return product;
                }))
                .orElseThrow(() -> new NotFoundException("Product not found with ID: " + id));
    }

    @Cacheable(value = "products", key = "#slug")
    @Transactional(readOnly = true)
    public com.atelie.ecommerce.domain.catalog.model.Product findBySlug(String slug) {
        return productRepository.findBySlug(slug)
                .map(this::mapToDomain)
                .orElseThrow(() -> new NotFoundException("Product not found with slug: " + slug));
    }

    public com.atelie.ecommerce.domain.catalog.model.Product mapToDomain(ProductEntity entity) {
        if (entity == null) return null;
        
        log.debug("Mapeando produto ID: {}", entity.getId());
        try {
            com.atelie.ecommerce.domain.catalog.model.Product product = com.atelie.ecommerce.domain.catalog.model.Product.builder()
                    .id(entity.getId())
                    .name(entity.getName())
                    .description(entity.getDescription())
                    .slug(entity.getSlug())
                    .price(entity.getPrice())
                    .originalPrice(entity.getOriginalPrice())
                    .imageUrl(entity.getImageUrl())
                    .stockQuantity(entity.calculateTotalStockQuantity())
                    .discountPercentage(entity.getDiscountPercentage())
                    .categoryId(entity.getCategoryId())
                    .active(entity.getActive())
                    .alertEnabled(entity.getAlertEnabled())
                    .parentVariantId(entity.getParentVariantId())
                    .media(entity.getMedia() != null ? entity.getMedia().stream()
                            .map(m -> com.atelie.ecommerce.domain.catalog.model.ProductMedia.builder()
                                    .url(m.getUrl())
                                    .type(m.getType())
                                    .isMain(m.getIsCover())
                                    .build())
                            .collect(Collectors.toList()) : new ArrayList<>())
                    .marketplaceIds(entity.getMarketplaceIds() != null ? new ArrayList<>(entity.getMarketplaceIds()) : new ArrayList<>())
                    .weight(entity.getWeight())
                    .height(entity.getHeight())
                    .width(entity.getWidth())
                    .length(entity.getLength())
                    .createdAt(entity.getCreatedAt())
                    .updatedAt(entity.getUpdatedAt())
                    .variants(entity.getVariants() != null ? entity.getVariants().stream().map(this::mapVariantToDomain).collect(Collectors.toList()) : new ArrayList<>())
                    .build();
            log.debug("Mapeamento concluído para produto ID: {}", entity.getId());
            return product;
        } catch (Exception e) {
            log.error("ERRO CRÍTICO no mapToDomain para ID {}. Categoria: {}. Variantes: {}. Erro: {}", 
                    entity.getId(), 
                    entity.getCategory() != null ? entity.getCategory().getId() : "N/A",
                    entity.getVariants() != null ? entity.getVariants().size() : "N/A",
                    e.getMessage(), e);
            throw e;
        }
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
                .media(entity.getMedia() != null ? entity.getMedia().stream()
                        .map(m -> com.atelie.ecommerce.domain.catalog.model.ProductMedia.builder()
                                .url(m.getUrl())
                                .type(m.getType())
                                .isMain(m.getIsCover())
                                .build())
                        .collect(Collectors.toList()) : new ArrayList<>())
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
        
        // Remover flags de variants antigas no DB se estivermos sobrepondo (Cuidado extra para evitar 409)
        if (!isNew && product.getVariants() != null) {
            variantRepository.resetMainVariant(entity.getId());
        }

        // Mapear campos base (Nome, Descrição, Categoria)
        mapToEntity(product, entity);

        if (product.getCategoryId() != null) {
            CategoryEntity category = categoryRepository.findById(product.getCategoryId())
                    .orElseThrow(() -> new NotFoundException("Categoria não encontrada: " + product.getCategoryId()));
            entity.setCategory(category);
        }

        // Gestão de Variantes - Processamento Unificado
        if (product.getVariants() != null && !product.getVariants().isEmpty()) {
            // Se for novo ou se estivermos substituindo tudo, limpamos a coleção managed
            if (isNew) {
                entity.getVariants().clear();
            }
            
            Map<UUID, ProductVariantEntity> domainIdToEntityMap = new HashMap<>();
            List<ProductVariantEntity> variantEntities = new ArrayList<>();

            for (var vDto : product.getVariants()) {
                ProductVariantEntity ve = new ProductVariantEntity();
                
                // Se for Update, tentar reaproveitar ID para não quebrar referências (opcional, mas prepareVariants já lida com novos UUIDs)
                mapVariantToEntity(vDto, ve, entity, product);
                ve.setProduct(entity);
                
                if (vDto.getId() != null) {
                    domainIdToEntityMap.put(vDto.getId(), ve);
                }
                variantEntities.add(ve);
            }

            // Garante que APENAS UM isMain seja true na coleção antes da persistência
            UUID explicitParentId = product.getParentVariantId();
            boolean foundMain = false;

            // 1. Prioridade para o parentVariantId explícito
            if (explicitParentId != null && domainIdToEntityMap.containsKey(explicitParentId)) {
                domainIdToEntityMap.get(explicitParentId).setIsMain(true);
                foundMain = true;
            }

            // 2. Se não achou, mantém o primeiro que veio com isMain=true do DTO
            if (!foundMain) {
                for (var ve : variantEntities) {
                    if (Boolean.TRUE.equals(ve.getIsMain())) {
                        foundMain = true;
                        break;
                    }
                }
            }

            // 3. Fallback: Se ainda não tem main, marca o primeiro
            if (!foundMain && !variantEntities.isEmpty()) {
                variantEntities.get(0).setIsMain(true);
            }

            // Segurança final: Garante que NÃO existam dois mains no lote atual
            boolean setOne = false;
            for (var ve : variantEntities) {
                if (Boolean.TRUE.equals(ve.getIsMain())) {
                    if (setOne) ve.setIsMain(false);
                    else setOne = true;
                }
            }

            if (isNew) {
                entity.getVariants().addAll(variantEntities);
            } else {
                // Para update, usamos a lógica de diff do updateVariants
                updateVariants(entity, product.getVariants(), product);
            }
        }

        // Processar IDs e SKUs finais
        List<ProductVariantEntity> finalVariants = new ArrayList<>(entity.getVariants());
        prepareVariants(entity, finalVariants, isNew);
        validateVariantsSku(entity, finalVariants);

        // Mapear imagens e marketplaces
        sanitizeAndMapEntityImages(entity, finalVariants, product, cidMap);
        handleMarketplaces(entity);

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

        try {
            ProductEntity saved = productRepository.save(entity);
            if (saved == null) saved = entity;

            eventPublisher.publishEvent(new ProductSavedEvent(saved.getId(), isNew));
            syncMarketplaces(saved);

            return mapToDomain(saved);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            log.error("CONFLITO DE PERSISTÊNCIA (409): Erro ao salvar produto {}. Detalhes: {}", entity.getName(), e.getMostSpecificCause().getMessage());
            throw e; // GlobalExceptionHandler tratará e mostrará o log detalhado
        }
    }

    @CacheEvict(value = "products", allEntries = true)
    @Transactional
    public com.atelie.ecommerce.domain.catalog.model.Product updateProduct(UUID id, com.atelie.ecommerce.domain.catalog.model.Product product,
            MultipartFile[] images) {
        log.info("DEBUG: Iniciando updateProduct para ID: {}", id);
        ProductEntity existing = productRepository.findByIdWithLock(id)
                .orElseThrow(() -> new NotFoundException("Produto não encontrado: " + id));

        Set<String> oldUrls = collectAllImageUrls(existing);
        Set<ServiceProviderEntity> oldMarketplaces = new HashSet<>(existing.getMarketplaces());

        Map<String, String> cidMap = uploadAndMapImages(images);
        
        // Resetar flags no banco ANTES para facilitar o diff do Hibernate
        variantRepository.resetMainVariant(id);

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

        List<InventoryMovementRequest> movements = new ArrayList<>();
        if (product.getVariants() != null) {
            movements = updateVariants(existing, product.getVariants(), product);
            // Validação estrita de SKUs
            validateVariantsSku(existing, new ArrayList<>(existing.getVariants()));
        }

        // Processamento comum (independentemente de ter variantes no payload ou não)
        sanitizeAndMapEntityImages(existing, existing.getVariants() != null ? new ArrayList<>(existing.getVariants()) : null, product, cidMap);
        syncImagesFromVariants(existing);

        // Deletar imagens removidas do Cloudinary
        Set<String> newUrls = collectAllImageUrls(existing);
        oldUrls.stream()
                .filter(url -> !newUrls.contains(url))
                .forEach(this::deleteImageFromCloudinary);

        existing.setUpdatedAt(LocalDateTime.now());
        ProductEntity saved = productRepository.save(existing);

        // EXECUTAR MOVIMENTAÇÕES APÓS SAVE - Garante que novas variantes já existem no DB
        for (InventoryMovementRequest req : movements) {
            inventoryService.addMovement(req.variantId(), req.type(), req.quantity(), req.reason(), "ProductService");
        }

        eventPublisher.publishEvent(new ProductSavedEvent(saved.getId(), false));
        handleRemovedMarketplaces(oldMarketplaces, saved);
        syncMarketplaces(saved);

        return mapToDomain(saved);
    }

    private void mapToEntity(com.atelie.ecommerce.domain.catalog.model.Product domain, ProductEntity entity) {
        entity.setName(domain.getName());
        entity.setDescription(domain.getDescription());
        entity.setCategoryId(domain.getCategoryId());
        
        // Sincronizar campos comerciais via proxy (Garante que a variante principal reflita os campos do "Produto")
        if (domain.getPrice() != null) entity.setPrice(domain.getPrice());
        if (domain.getOriginalPrice() != null) entity.setOriginalPrice(domain.getOriginalPrice());
        if (domain.getWeight() != null) entity.setWeight(domain.getWeight());
        if (domain.getHeight() != null) entity.setHeight(domain.getHeight());
        if (domain.getWidth() != null) entity.setWidth(domain.getWidth());
        if (domain.getLength() != null) entity.setLength(domain.getLength());
        // O estoque (stockQuantity) no nível do produto só é mapeado se não houver variantes,
        // caso contrário, o estoque é gerenciado individualmente em cada variante.
        if (domain.getStockQuantity() != null && (domain.getVariants() == null || domain.getVariants().isEmpty())) {
            entity.setStockQuantity(domain.getStockQuantity());
        }

        if (domain.getSlug() != null && !domain.getSlug().isBlank()) {
            entity.setSlug(domain.getSlug());
        }
        entity.setActive(domain.getActive() != null ? domain.getActive() : (entity.getActive() != null ? entity.getActive() : true));
        entity.setAlertEnabled(domain.getAlertEnabled() != null ? domain.getAlertEnabled() : (entity.getAlertEnabled() != null ? entity.getAlertEnabled() : false));
        
        entity.setMarketplaceIds(domain.getMarketplaceIds() != null ? new ArrayList<>(domain.getMarketplaceIds()) : new ArrayList<>());
        entity.setParentVariantId(domain.getParentVariantId());
    }

    private void mapVariantToEntity(com.atelie.ecommerce.domain.catalog.model.ProductVariant domain, ProductVariantEntity entity, ProductEntity entityParent, com.atelie.ecommerce.domain.catalog.model.Product productDto) {
        if (domain == null || entity == null) return;
        
        // Regra de Negócio: Frontend nunca gera IDs para novas entidades. 
        // Se a entidade já existe, o ID já está setado na instância managed buscada pelo repositório.
        
        if (domain.getSku() != null && !domain.getSku().isBlank()) {
            entity.setSku(domain.getSku());
        }
        if (domain.getGtin() != null) {
            entity.setGtin(domain.getGtin());
        }
        entity.setName(domain.getName());
        entity.setDescription(domain.getDescription());
        entity.setPrice(domain.getPrice());
        entity.setOriginalPrice(domain.getOriginalPrice());
        entity.setStockQuantity(domain.getStockQuantity());
        entity.setColor(domain.getColor());
        entity.setSize(domain.getSize());
        
        // Herança de dimensões do DTO do produto se nulo na variante DTO
        entity.setWeight(domain.getWeight() != null ? domain.getWeight() : (productDto != null ? productDto.getWeight() : null));
        entity.setHeight(domain.getHeight() != null ? domain.getHeight() : (productDto != null ? productDto.getHeight() : null));
        entity.setWidth(domain.getWidth() != null ? domain.getWidth() : (productDto != null ? productDto.getWidth() : null));
        entity.setLength(domain.getLength() != null ? domain.getLength() : (productDto != null ? productDto.getLength() : null));
        
        entity.setIsMain(domain.getIsMain() != null ? domain.getIsMain() : (entity.getIsMain() != null ? entity.getIsMain() : false));
        entity.setActive(domain.getActive() != null ? domain.getActive() : (entity.getActive() != null ? entity.getActive() : true));
        
        // Gestão de mídias delegada exclusivamente ao método syncMedia via ProductService
        // para evitar remoção acidental de vídeos (vide ProductVariant.getImages() filter)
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

    private void sanitizeAndMapEntityImages(ProductEntity productEntity, List<ProductVariantEntity> variants,
            com.atelie.ecommerce.domain.catalog.model.Product productDTO,
            Map<String, String> cidMap) {
        
        // Sincronização de mídias delegada exclusivamente às variantes.
        // O produto pai apenas agrega essas mídias dinamicamente no seu getMedia().

        if (variants != null && productDTO != null && productDTO.getVariants() != null) {
            List<com.atelie.ecommerce.domain.catalog.model.ProductVariant> dtoVariants = productDTO.getVariants();
            
            // CRITICAL FIX: Matching híbrido para resolver a variante DTO correspondente:
            //   1. Por ID (UUID) — Cenário de Update onde IDs são estáveis
            //   2. Por SKU — Fallback para novas variantes com SKU já atribuído
            //   3. Por índice — Último recurso quando não há cruzamento por ID/SKU
            // A iteração antiga era puramente por índice, o que cruzava mídias quando
            // a ordem do Set<Entity> diferia da ordem da List<DTO>.
            Map<UUID, com.atelie.ecommerce.domain.catalog.model.ProductVariant> dtoById = new HashMap<>();
            Map<String, com.atelie.ecommerce.domain.catalog.model.ProductVariant> dtoBySku = new HashMap<>();
            for (com.atelie.ecommerce.domain.catalog.model.ProductVariant vDto : dtoVariants) {
                if (vDto.getId() != null) {
                    dtoById.put(vDto.getId(), vDto);
                }
                if (vDto.getSku() != null && !vDto.getSku().isBlank()) {
                    dtoBySku.put(vDto.getSku(), vDto);
                }
            }

            // Rastrear DTOs já consumidos para evitar duplicação
            Set<com.atelie.ecommerce.domain.catalog.model.ProductVariant> usedDtos = new HashSet<>();
            List<ProductVariantEntity> variantList = new ArrayList<>(variants);

            for (int i = 0; i < variantList.size(); i++) {
                ProductVariantEntity v = variantList.get(i);
                List<com.atelie.ecommerce.domain.catalog.model.ProductMedia> domainMedia = null;
                Collection<String> domainImages = null;
                String domainImageUrl = null;

                // Matching nível 1: por ID
                com.atelie.ecommerce.domain.catalog.model.ProductVariant matchedDto = 
                    (v.getId() != null) ? dtoById.get(v.getId()) : null;

                // Matching nível 2: por SKU
                if (matchedDto == null && v.getSku() != null && !v.getSku().isBlank()) {
                    matchedDto = dtoBySku.get(v.getSku());
                }

                // Matching nível 3: por índice (fallback para save de novas variantes)
                if (matchedDto == null && i < dtoVariants.size() && !usedDtos.contains(dtoVariants.get(i))) {
                    matchedDto = dtoVariants.get(i);
                }

                if (matchedDto != null) {
                    usedDtos.add(matchedDto);
                    domainMedia = matchedDto.getMedia();
                    domainImages = matchedDto.getImages();
                    domainImageUrl = matchedDto.getImageUrl();
                }
                
                // Se as listas do DTO forem nulas, tenta usar as da entidade (fallback para edição parcial)
                Collection<String> finalImages = (domainImages != null && !domainImages.isEmpty()) ? domainImages : v.getImages();
                String finalMainUrl = (domainImageUrl != null && !domainImageUrl.isBlank()) ? domainImageUrl : v.getImageUrl();
                
                syncMedia(v, finalImages, finalMainUrl, domainMedia, cidMap);
            }
        } else if (variants != null) {
            // Sem DTO, apenas sincronizar com dados existentes na entidade
            for (ProductVariantEntity v : variants) {
                syncMedia(v, v.getImages(), v.getImageUrl(), null, cidMap);
            }
        }
    }

    private void syncMedia(Object target, Collection<String> images, String mainImageUrl, List<com.atelie.ecommerce.domain.catalog.model.ProductMedia> domainMedia, Map<String, String> cidMap) {
        Set<com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity> mediaSet;
        ProductEntity product = null;
        ProductVariantEntity variant = null;

        if (target instanceof ProductVariantEntity v) {
            mediaSet = v.getMedia();
            variant = v;
            product = v.getProduct();
        } else {
            return;
        }

        Set<String> processedUrls = new LinkedHashSet<>();
        if (images != null) {
            images.stream()
                .filter(url -> url != null && !url.startsWith("blob:") && !url.startsWith("data:"))
                .map(url -> replaceCid(url, cidMap))
                .filter(url -> url != null && !url.startsWith("cid:"))
                .forEach(processedUrls::add);
        }

        // NOVO: Incluir URLs do domainMedia explicitamente para garantir que vídeos (não retornados por getImages()) sejam mantidos
        if (domainMedia != null) {
            domainMedia.stream()
                .map(com.atelie.ecommerce.domain.catalog.model.ProductMedia::getUrl)
                .filter(url -> url != null && !url.startsWith("blob:") && !url.startsWith("data:"))
                .map(url -> replaceCid(url, cidMap))
                .filter(url -> url != null && !url.startsWith("cid:"))
                .forEach(processedUrls::add);
        }
        
        String resolvedMainUrl = replaceCid(mainImageUrl, cidMap);
        if (resolvedMainUrl != null && !resolvedMainUrl.startsWith("cid:") && !resolvedMainUrl.startsWith("blob:") && !resolvedMainUrl.startsWith("data:")) {
            processedUrls.add(resolvedMainUrl);
        }

        if (processedUrls.isEmpty()) {
            mediaSet.clear();
            return;
        }

        mediaSet.removeIf(m -> !processedUrls.contains(m.getUrl()));

        // CRITICAL: Limpar TODOS os covers ANTES de qualquer adição/modificação.
        // A tabela product_media possui um UNIQUE INDEX parcial:
        //   idx_product_media_cover ON product_media (variant_id) WHERE (is_cover = true)
        // Isso significa que no máximo 1 mídia por variante pode ter is_cover = true.
        // Se marcarmos covers individualmente durante a iteração, um flush intermediário
        // do Hibernate pode violar essa constraint. Portanto, primeiro removemos todos
        // os covers, depois iteramos, e finalmente marcamos exatamente um cover.
        mediaSet.forEach(m -> m.setIsCover(false));

        final ProductEntity finalProduct = product;
        final ProductVariantEntity finalVariant = variant;
        final List<com.atelie.ecommerce.domain.catalog.model.ProductMedia> finalDomainMedia = domainMedia;

        // Variável para rastrear o candidato a cover durante a iteração
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity coverCandidate = null;
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity firstImageFallback = null;

        int order = 0;
        for (String url : processedUrls) {
            final String finalUrl = url;
            final int currentOrder = order++;
            
            var mediaEntity = mediaSet.stream()
                    .filter(m -> m.getUrl().equals(finalUrl))
                    .findFirst()
                    .orElseGet(() -> {
                        var m = com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity.builder()
                                .url(finalUrl)
                                .product(finalProduct)
                                .variant(finalVariant)
                                .build();
                        mediaSet.add(m);
                        return m;
                    });

            mediaEntity.setSortOrder(currentOrder);
            
            // Determinar tipo: Priorizar detecção por URL se parecer vídeo, senão DTO, fallback para extensão
            String detectedType = null;
            
            // 1. Checagem prioritária por URL (Se o Cloudinary diz que é vídeo, É vídeo)
            String lowerUrl = url.toLowerCase();
            boolean isVideoUrl = lowerUrl.contains("/video/upload/") || lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".webm") || lowerUrl.endsWith(".mov") || lowerUrl.endsWith(".ogv");
            
            if (isVideoUrl) {
                detectedType = "VIDEO";
            } else if (finalDomainMedia != null) {
                // 2. Se não for vídeo óbvio pela URL, tenta o tipo do DTO
                detectedType = finalDomainMedia.stream()
                        .filter(dm -> dm.getUrl() != null && (dm.getUrl().equals(finalUrl) || (finalUrl.contains(dm.getUrl().replace("cid:", "")))))
                        .map(com.atelie.ecommerce.domain.catalog.model.ProductMedia::getType)
                        .filter(t -> t != null && !t.isBlank())
                        .findFirst()
                        .orElse(null);
            }

            // 3. Fallback final
            if (detectedType == null) {
                detectedType = "IMAGE";
            }
            
            mediaEntity.setType(detectedType);

            // Rastrear candidato a cover sem marcar ainda (evita violação de UNIQUE INDEX)
            boolean isMatch = url != null && resolvedMainUrl != null && url.trim().equalsIgnoreCase(resolvedMainUrl.trim());
            if (isMatch && !"VIDEO".equals(detectedType)) {
                coverCandidate = mediaEntity;
            }
            if (firstImageFallback == null && "IMAGE".equals(detectedType)) {
                firstImageFallback = mediaEntity;
            }
        }
        
        // Marcar exatamente UM cover no final (após toda a iteração, sem risco de flush intermediário)
        if (coverCandidate != null) {
            coverCandidate.setIsCover(true);
        } else if (firstImageFallback != null) {
            firstImageFallback.setIsCover(true);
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
    private void prepareVariants(ProductEntity product, List<ProductVariantEntity> variants, boolean isNew) {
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

            // Backend gera ID se estiver nulo (GeneratedValue lidará com isso no save, mas precisamos aqui para consistência se houver movimentos)
            if (v.getId() == null) {
                v.setId(UUID.randomUUID());
            }
            if (product.getId() == null) {
                product.setId(UUID.randomUUID());
            }
            if (v.getSku() == null || v.getSku().isBlank()) {
                v.setSku(generateAutoSku(product, i + 1));
            }
            if (v.getName() == null || v.getName().isBlank()) v.setName("Variante sem título");
            if (v.getPrice() == null) v.setPrice(BigDecimal.ZERO);
            if (v.getStockQuantity() == null) v.setStockQuantity(0);
            if (v.getActive() == null) v.setActive(true);
            if (v.getIsMain() == null) v.setIsMain(false);

            product.getVariants().add(v);
        }
    }

    private String generateAutoSku(ProductEntity product, int index) {
        return "SKU-" + product.getId().toString().substring(0, 8).toUpperCase() + "-" + index + "-" 
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }

    private void createDefaultVariant(ProductEntity product) {
        ProductVariantEntity defaultVariant = new ProductVariantEntity(
                product,
                generateAutoSku(product, 1),
                gtinGenerator.generateInternalEan13(),
                BigDecimal.ZERO,
                0, // Estoque inicial sempre 0 em variante default nova
                null, // color
                null, // size
                true);
        defaultVariant.setId(UUID.randomUUID());
        defaultVariant.setCreatedAt(LocalDateTime.now());
        defaultVariant.setUpdatedAt(LocalDateTime.now());

        if (product.getVariants() == null) {
            product.setVariants(new LinkedHashSet<>());
        }
        product.getVariants().add(defaultVariant);
    }

    private ProductEntity findEntityById(UUID id) {
        return productRepository.findById(id)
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

        // Coletar todas as mídias antes de deletar o produto
        Set<ProductMediaEntity> allMedia = product.getAllMedia();
        
        // Opcional: Limpar itens do carrinho, pois o produto não está mais disponível
        cartItemRepository.deleteByProductId(id);

        // HARD DELETE: Removemos o produto do banco. 
        // A integridade dos pedidos é mantida via ON DELETE SET NULL no banco (V1)
        // e pelos dados redundantes (nome, sku, preço) salvos no OrderItem.
        productRepository.delete(product);

        // Limpar mídia do Cloudinary após confirmar deleção no banco
        allMedia.forEach(this::deleteMediaFromCloudinary);
        
        log.info("Produto {} excluído permanentemente (Hard Delete) com suas mídias", id);
    }

    @CacheEvict(value = "products", key = "#id")
    @Transactional
    public void toggleProductActive(UUID id) {
        ProductEntity product = findEntityById(id);
        product.setActive(product.getActive() == null || !product.getActive());
        productRepository.save(product);
    }

    private void deleteMediaFromCloudinary(ProductMediaEntity media) {
        if (media == null || media.getUrl() == null) return;
        
        String publicId = cloudinaryService.extractPublicId(media.getUrl());
        String resourceType = (media.getType() != null) ? media.getType().toLowerCase() : "image";
        
        if (publicId != null) {
            try {
                cloudinaryService.delete(publicId, resourceType);
                log.info("Recurso excluído do Cloudinary: {} ({})", publicId, resourceType);
            } catch (Exception e) {
                log.error("Falha ao deletar recurso do Cloudinary: {} ({})", publicId, resourceType, e);
            }
        }
    }

    private void deleteImageFromCloudinary(String url) {
        // Legado/Interno: Assume imagem se vier apenas URL
        String publicId = cloudinaryService.extractPublicId(url);
        if (publicId != null) {
            cloudinaryService.delete(publicId, "image");
        }
    }

    private List<InventoryMovementRequest> updateVariants(ProductEntity existing, List<com.atelie.ecommerce.domain.catalog.model.ProductVariant> newVariants, com.atelie.ecommerce.domain.catalog.model.Product productDTO) {
        if (existing.getVariants() == null) {
            existing.setVariants(new LinkedHashSet<>());
        }

        List<InventoryMovementRequest> movements = new ArrayList<>();
        Map<UUID, ProductVariantEntity> existingById = existing.getVariants().stream()
                .filter(v -> v.getId() != null)
                .collect(Collectors.toMap(ProductVariantEntity::getId, v -> v, (v1, v2) -> v1));

        List<ProductVariantEntity> toKeep = new ArrayList<>();
        List<ProductVariantEntity> toAdd = new ArrayList<>();

        for (com.atelie.ecommerce.domain.catalog.model.ProductVariant v : newVariants) {
            ProductVariantEntity existingVariant = null;
            if (v.getId() != null && existingById.containsKey(v.getId())) {
                existingVariant = existingById.get(v.getId());
            }

            if (existingVariant != null) {
                int oldVStock = existingVariant.getStockQuantity() != null ? existingVariant.getStockQuantity() : 0;
                int newVStock = v.getStockQuantity() != null ? v.getStockQuantity() : 0;

                mapVariantToEntity(v, existingVariant, existing, productDTO);
                
                if (v.getSku() != null && !v.getSku().isBlank()) {
                    existingVariant.setSku(v.getSku());
                }
                existingVariant.setStockQuantity(newVStock);
                existingVariant.setUpdatedAt(LocalDateTime.now());
                
                toKeep.add(existingVariant);

                if (oldVStock != newVStock) {
                    movements.add(new InventoryMovementRequest(existingVariant.getId(), 
                        newVStock > oldVStock ? MovementType.IN : MovementType.OUT,
                        Math.abs(newVStock - oldVStock), "Ajuste de variante manual"));
                }
            } else {
                ProductVariantEntity variantEntity = new ProductVariantEntity();
                variantEntity.setProduct(existing);
                // Regra de Negócio: Ignorar ID do frontend para novas variantes (evita estado "detached")
                variantEntity.setId(UUID.randomUUID());
                mapVariantToEntity(v, variantEntity, existing, productDTO);
                variantEntity.setCreatedAt(LocalDateTime.now());
                variantEntity.setUpdatedAt(LocalDateTime.now());

                if (variantEntity.getSku() == null || variantEntity.getSku().isBlank()) {
                    variantEntity.setSku(generateAutoSku(existing, existing.getVariants().size() + toAdd.size() + 1));
                }
                
                toAdd.add(variantEntity);
                movements.add(new InventoryMovementRequest(variantEntity.getId(), MovementType.IN, variantEntity.getStockQuantity(), 
                        "Nova variante adicionada"));
            }
        }

        List<ProductVariantEntity> allForValidation = new ArrayList<>(existing.getVariants());
        for (ProductVariantEntity v : toKeep) {
            if (!allForValidation.contains(v)) allForValidation.add(v);
        }
        allForValidation.addAll(toAdd);
        
        validateVariantsSku(existing, allForValidation);

        existing.getVariants().removeIf(v -> !toKeep.contains(v) && !toAdd.contains(v));
        existing.getVariants().addAll(toAdd);
        return movements;
    }

    // Método applyInheritanceToVariants removido conforme solicitação de remoção de herança automática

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
            results = productRepository.findByMarketplaces_CodeAndCategory_IdAndActiveTrue(marketplace, categoryId, pageable);
        } else if (categoryId != null) {
            results = productRepository.findByCategory_Id(categoryId, pageable);
        } else if (marketplace != null) {
            results = productRepository.findByMarketplaces_CodeAndActiveTrue(marketplace, pageable);
        } else {
            results = productRepository.findByActiveTrue(pageable);
        }
        return results.map(this::mapToDomain);
    }

    @Transactional(readOnly = true)
    public Page<com.atelie.ecommerce.domain.catalog.model.Product> searchAndFilterProducts(String query, UUID categoryId, String marketplace, String stockFilter, Pageable pageable) {
        org.springframework.data.jpa.domain.Specification<ProductEntity> spec = com.atelie.ecommerce.infrastructure.persistence.product.ProductSpecification.filterProducts(query, categoryId, marketplace, stockFilter);
        Page<ProductEntity> results = productRepository.findAll(spec, pageable);
        return results.map(this::mapToDomain);
    }

    @Transactional(readOnly = true)
    public Page<com.atelie.ecommerce.domain.catalog.model.Product> searchProducts(String query, Pageable pageable) {
        if (query == null || query.isBlank()) {
            return getAllActiveProducts(null, null, pageable);
        }

        // Full-text search com stemming pt-BR (velas → vela, ervas → erva)
        Page<ProductEntity> results = productRepository.fullTextSearch(query, pageable);
        
        // Fallback: busca parcial por substring caso o full-text não retorne resultados usando a nova normalização de busca (ProductSpecification)
        if (results == null || results.isEmpty()) {
            return searchAndFilterProducts(query, null, null, null, pageable);
        }
        
        return results.map(this::mapToDomain);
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
            // 1. Tenta encontrar a variante pai base
            ProductVariantEntity parentVariant = null;
            
            // 1.a Prioriza encontrar por isMain (que já pode ter sido mapeado do DTO via domainIdToEntityMap)
            // Certificando-se de que a variante marcada como principal também está ativa (fallback de segurança)
            parentVariant = product.getVariants().stream()
                .filter(v -> Boolean.TRUE.equals(v.getIsMain()) && Boolean.TRUE.equals(v.getActive()))
                .findFirst()
                .orElse(null);

            // 1.b Se não encontrou por isMain, tenta encontrar pelo ID Real (caso de update com IDs já persistidos)
            if (parentVariant == null && product.getParentVariantId() != null) {
                parentVariant = product.getVariants().stream()
                    .filter(v -> v.getId() != null && v.getId().equals(product.getParentVariantId()))
                    .findFirst()
                    .orElse(null);
            }

            // 2. Fallback final: Pega a primeira ativa ou simplesmente a primeira disponível
            if (parentVariant == null) {
                parentVariant = product.getVariants().stream()
                        .filter(v -> Boolean.TRUE.equals(v.getActive()))
                        .findFirst()
                        .orElse(product.getVariants().iterator().next());
            }

            // 3. Garantir consistência: apenas UM isMain = true e atualizar parentVariantId no produto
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
            
        }
    }

    private void validateVariantsSku(ProductEntity product, List<ProductVariantEntity> variants) {
        if (variants == null || product == null) return;
        
        Set<String> seenSkusInPayload = new HashSet<>();
        for (ProductVariantEntity v : variants) {
            String sku = v.getSku();
            
            // 1. Se SKU está vazio, gera um automático
            if (sku == null || sku.isBlank()) {
                sku = generateAutoSku(product, seenSkusInPayload.size() + 1);
            }
            
            // 2. Resolver conflito dentro do próprio payload (Strict Validation)
            if (seenSkusInPayload.contains(sku)) {
                log.error("SKU duplicado detectado no payload: {}", sku);
                throw new DuplicateResourceException("O SKU '" + sku + "' está duplicado na requisição.");
            }
            v.setSku(sku);
            seenSkusInPayload.add(sku);
            
            // 3. Resolver conflito com o Banco de Dados (Strict Validation)
            final String currentSku = sku;
            UUID currentId = v.getId();
            
            if (variantRepository.existsBySku(currentSku)) {
                variantRepository.findBySku(currentSku).ifPresent(found -> {
                    if (currentId == null || !found.getId().equals(currentId)) {
                        log.error("Conflito de SKU detectado: {} já pertence ao produto {} (variante {})", 
                            currentSku, found.getProduct().getName(), found.getId());
                        throw new DuplicateResourceException("O SKU '" + currentSku + "' já está em uso pelo produto: " + found.getProduct().getName());
                    }
                });
                
                // Fallback para testes que stubam apenas existsBySku
                if (!variantRepository.findBySku(currentSku).isPresent()) {
                    throw new DuplicateResourceException("O SKU '" + currentSku + "' já está em uso.");
                }
            }
        }
    }
}
