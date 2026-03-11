package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductRepository;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.infrastructure.service.media.MediaStorageService;
import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.List;
import java.time.LocalDateTime;
import java.util.stream.Collectors;
import com.fasterxml.jackson.annotation.JsonProperty;

import com.atelie.ecommerce.api.catalog.product.dto.CreateProductRequest;
import com.atelie.ecommerce.api.catalog.product.dto.CreateVariantRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductResponse;
import com.atelie.ecommerce.api.catalog.product.dto.ProductVariantResponse;
import com.atelie.ecommerce.api.catalog.product.dto.ProductMediaResponse;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductRepository productRepository;
    private final ProductService productService;
    private final MediaStorageService mediaStorageService;

    public ProductController(ProductRepository productRepository,
            ProductService productService,
            MediaStorageService mediaStorageService) {
        this.productRepository = productRepository;
        this.productService = productService;
        this.mediaStorageService = mediaStorageService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAll(
            @RequestParam(required = false) String slug,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String marketplace,
            org.springframework.data.domain.Pageable pageable) {

        if (slug != null) {
            return productRepository.findBySlugAndDeletedFalse(slug)
                    .map(this::toResponse)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }

        if (q != null && !q.isBlank()) {
            return ResponseEntity.ok(productService.searchProducts(q, pageable).map(this::toResponse));
        }

        if (marketplace != null && !marketplace.isBlank()) {
            if (categoryId != null) {
                return ResponseEntity.ok(productRepository
                        .findByMarketplaces_CodeAndCategory_IdAndActiveTrueAndDeletedFalse(marketplace, categoryId, pageable).map(this::toResponse));
            }
            return ResponseEntity.ok(productRepository.findByMarketplaces_CodeAndActiveTrueAndDeletedFalse(marketplace, pageable).map(this::toResponse));
        }

        if (categoryId != null) {
            return ResponseEntity.ok(productRepository.findByCategory_IdAndDeletedFalse(categoryId, pageable).map(this::toResponse));
        }

        return ResponseEntity.ok(productRepository.findByDeletedFalse(pageable).map(this::toResponse));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ProductResponse> getById(@PathVariable UUID id) {
        return productRepository.findByIdAndDeletedFalse(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping(consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Transactional
    public ResponseEntity<?> create(
            @RequestPart("product") CreateProductRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {

        validateRequest(request);

        ProductEntity product = mapRequestToEntity(request);
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());
        product.setActive(request.getActive() != null ? request.getActive() : true);

        List<com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity> variants = mapRequestVariantsToEntities(request.getVariants());

        ProductEntity savedProduct = productService.saveProduct(product, request.getCategoryId(), variants, images);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(savedProduct));
    }

    @PutMapping(value = "/{id}", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Transactional
    public ResponseEntity<?> update(
            @PathVariable UUID id,
            @RequestPart("product") CreateProductRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {

        validateRequest(request);

        ProductEntity existing = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("Produto não encontrado"));

        existing.setName(request.getName());
        existing.setDescription(request.getDescription());
        existing.setPrice(request.getPrice());
        existing.setOriginalPrice(request.getOriginalPrice());
        existing.setCategoryId(request.getCategoryId());
        existing.setActive(request.getActive() != null ? request.getActive() : existing.getActive());
        
        // Atualizar Dimensões e Peso
        if (request.getWeight() != null) existing.setWeight(request.getWeight());
        if (request.getHeight() != null) existing.setHeight(request.getHeight());
        if (request.getWidth() != null) existing.setWidth(request.getWidth());
        if (request.getLength() != null) existing.setLength(request.getLength());
        
        if (request.getMarketplaceIds() != null) {
            existing.setMarketplaceIds(request.getMarketplaceIds());
        }

        existing.setParentVariantId(request.getParentVariantId());
        existing.setImageUrl(request.getImageUrl());
        if (request.getMedia() != null) {
            existing.setImages(request.getMedia().stream()
                    .map(CreateProductRequest.MediaItem::url)
                    .collect(Collectors.toCollection(LinkedHashSet::new)));
            
            // Definir imageUrl se houver uma mídia marcada como isMain
            request.getMedia().stream()
                    .filter(CreateProductRequest.MediaItem::isMain)
                    .findFirst()
                    .ifPresent(m -> existing.setImageUrl(m.url()));
        }

        List<com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity> variants = mapRequestVariantsToEntities(request.getVariants());

        return ResponseEntity.ok(toResponse(productService.updateProduct(id, existing, variants, images)));
    }

    private void validateRequest(CreateProductRequest request) {
        if (request.getCategoryId() == null) {
            throw new BusinessException("A categoria é obrigatória.");
        }

        if (request.getPrice() == null || request.getPrice().compareTo(java.math.BigDecimal.ZERO) < 0) {
            throw new BusinessException("O preço deve ser maior ou igual a zero.");
        }
    }

    private List<com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity> mapRequestVariantsToEntities(List<CreateProductRequest.VariantRequest> variantRequests) {
        if (variantRequests == null) return new ArrayList<>();
        
        return variantRequests.stream().map(v -> {
            com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity variant = new com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity();
            variant.setId(v.id());
            variant.setSku(v.sku());
            variant.setPrice(v.price());
            variant.setOriginalPrice(v.originalPrice());
            variant.setStockQuantity(v.stock() != null ? v.stock() : 0);
            variant.setName(v.name());
            variant.setDescription(v.description());
            variant.setActive(true);
            
            // Attributes map to JSON
            if (v.attributes() != null) {
                try {
                    variant.setAttributesJson(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(v.attributes()));
                } catch (Exception e) {
                    variant.setAttributesJson("{}");
                }
            }
            
            variant.setImageUrl(v.imageUrl());
            if (v.media() != null) {
                variant.setImages(v.media().stream().map(CreateProductRequest.MediaItem::url).collect(Collectors.toCollection(LinkedHashSet::new)));
                
                // Definir imageUrl se houver uma mídia marcada como isMain
                v.media().stream()
                        .filter(CreateProductRequest.MediaItem::isMain)
                        .findFirst()
                        .ifPresent(m -> variant.setImageUrl(m.url()));
            }
            
            return variant;
        }).collect(Collectors.toList());
    }

    private ProductEntity mapRequestToEntity(CreateProductRequest request) {
        ProductEntity product = new ProductEntity();
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setOriginalPrice(request.getOriginalPrice());
        product.setCategoryId(request.getCategoryId());
        product.setActive(request.getActive() != null ? request.getActive() : true);
        
        // Dimensões e Peso
        product.setWeight(request.getWeight() != null ? request.getWeight() : java.math.BigDecimal.ZERO);
        product.setHeight(request.getHeight() != null ? request.getHeight() : java.math.BigDecimal.ZERO);
        product.setWidth(request.getWidth() != null ? request.getWidth() : java.math.BigDecimal.ZERO);
        product.setLength(request.getLength() != null ? request.getLength() : java.math.BigDecimal.ZERO);
        
        // Marketplace Ids
        product.setMarketplaceIds(request.getMarketplaceIds());
        
        product.setParentVariantId(request.getParentVariantId());
        product.setImageUrl(request.getImageUrl());
        if (request.getMedia() != null) {
            product.setImages(request.getMedia().stream()
                    .map(CreateProductRequest.MediaItem::url)
                    .collect(Collectors.toCollection(LinkedHashSet::new)));
            
            // Definir imageUrl se houver uma mídia marcada como isMain
            request.getMedia().stream()
                    .filter(CreateProductRequest.MediaItem::isMain)
                    .findFirst()
                    .ifPresent(m -> product.setImageUrl(m.url()));
        }
        
        return product;
    }


    private ProductResponse toResponse(ProductEntity entity) {
        if (entity == null) return null;
        List<String> images = entity.getImages() != null ? new ArrayList<>(entity.getImages()) : new ArrayList<>();
        
        return ProductResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .price(entity.getPrice())
                .originalPrice(entity.getOriginalPrice())
                .lastNotifiedPrice(entity.getLastNotifiedPrice())
                .stockQuantity(entity.getStockQuantity())
                .weight(entity.getWeight())
                .height(entity.getHeight())
                .width(entity.getWidth())
                .length(entity.getLength())
                .imageUrl(entity.getImageUrl())
                .discountPercentage(entity.getDiscountPercentage())
                .categoryId(entity.getCategoryId())
                .images(images)
                .media(buildMediaResponse(entity.getImageUrl(), images))
                .variants(entity.getVariants() != null ? entity.getVariants().stream().map(this::toVariantResponse).collect(Collectors.toList()) : null)
                .marketplaceIds(entity.getMarketplaceIds())
                .active(entity.getActive())
                .alertEnabled(entity.getAlertEnabled())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .slug(entity.getSlug())
                .parentVariantId(entity.getParentVariantId())
                .build();
    }

    private ProductVariantResponse toVariantResponse(com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity variant) {
        if (variant == null) return null;
        List<String> images = variant.getImages() != null ? new ArrayList<>(variant.getImages()) : new ArrayList<>();
        
        return ProductVariantResponse.builder()
                .id(variant.getId())
                .sku(variant.getSku())
                .gtin(variant.getGtin())
                .name(variant.getName())
                .description(variant.getDescription())
                .price(variant.getPrice())
                .originalPrice(variant.getOriginalPrice())
                .stockQuantity(variant.getStockQuantity())
                .attributesJson(variant.getAttributesJson())
                .imageUrl(variant.getImageUrl())
                .images(images)
                .media(buildMediaResponse(variant.getImageUrl(), images))
                .active(variant.getActive())
                .createdAt(variant.getCreatedAt())
                .updatedAt(variant.getUpdatedAt())
                .build();
    }

    @PostMapping("/upload-image")
    public ResponseEntity<?> uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            var mediaAsset = mediaStorageService.upload(file, "product-image", true);
            Map<String, String> response = new HashMap<>();
            response.put("id", mediaAsset.getId().toString());
            response.put("url", "/api/media/public/" + mediaAsset.getId());
            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body("Falha no upload: " + ex.getMessage());
        }
    }

    @PutMapping("/{id}/toggle-alert")
    public ResponseEntity<Void> toggleAlert(@PathVariable UUID id) {
        productService.toggleAlert(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/generate-description")
    public ResponseEntity<?> generateDescription(@RequestBody Map<String, String> payload) {
        String title = payload.get("title");
        String imageUrl = payload.get("imageUrl");

        if (title == null || title.isBlank() || imageUrl == null || imageUrl.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Título e imagem são obrigatórios."));
        }

        try {
            Map<String, String> desc = productService.generateProductInfo(title, imageUrl);
            return ResponseEntity.ok(desc);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Erro ao processar IA."));
        }
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<Void> toggleActive(@PathVariable UUID id) {
        productService.toggleProductActive(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    private List<ProductMediaResponse> buildMediaResponse(String mainImageUrl, List<String> images) {
        if (images == null) return new ArrayList<>();
        return images.stream().map(url -> {
            String type = "IMAGE";
            if (url != null) {
                String lower = url.toLowerCase();
                if (lower.endsWith(".mp4") || lower.endsWith(".webm") || lower.endsWith(".mov")) {
                    type = "VIDEO";
                }
            }
            return ProductMediaResponse.builder()
                    .url(url)
                    .type(type)
                    .isMain(url != null && url.equals(mainImageUrl))
                    .build();
        }).collect(Collectors.toList());
    }
}
