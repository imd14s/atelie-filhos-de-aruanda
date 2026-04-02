package com.atelie.ecommerce.api.catalog.product;


import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.infrastructure.service.media.MediaStorageService;
import com.atelie.ecommerce.api.common.exception.BusinessException;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;

import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.List;

import java.util.stream.Collectors;


import lombok.extern.slf4j.Slf4j;
import com.atelie.ecommerce.api.catalog.product.dto.ProductCreateRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductUpdateRequest;

import com.atelie.ecommerce.api.catalog.product.dto.ProductResponse;
import com.atelie.ecommerce.api.catalog.product.dto.ProductVariantResponse;
import com.atelie.ecommerce.api.catalog.product.dto.ProductMediaResponse;

@Slf4j
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final MediaStorageService mediaStorageService;

    public ProductController(ProductService productService,
            MediaStorageService mediaStorageService) {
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
            @RequestParam(required = false) String stockFilter,
            org.springframework.data.domain.Pageable pageable) {

        if (slug != null) {
            return ResponseEntity.ok(toResponse(productService.findBySlug(slug)));
        }

        return ResponseEntity.ok(productService.searchAndFilterProducts(q, categoryId, marketplace, stockFilter, pageable).map(this::toResponse));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ProductResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(toResponse(productService.findById(id)));
    }

    @PostMapping(consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Transactional
    public ResponseEntity<ProductResponse> create(
            @RequestPart("product") ProductCreateRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {

        validateRequest(request);

        com.atelie.ecommerce.domain.catalog.model.Product product = mapCreateRequestToDomain(request);
        com.atelie.ecommerce.domain.catalog.model.Product savedProduct = productService.saveProduct(product, images);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(savedProduct));
    }

    @PutMapping(value = "/{id}", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Transactional
    public ResponseEntity<ProductResponse> update(
            @PathVariable UUID id,
            @RequestPart("product") ProductUpdateRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {
        log.info("DEBUG: Controller recebeu update para ID: {}", id);

        validateRequest(request);

        com.atelie.ecommerce.domain.catalog.model.Product product = mapUpdateRequestToDomain(request);
        product.setId(id); // Garantir que o ID da URL seja usado

        com.atelie.ecommerce.domain.catalog.model.Product updatedProduct = productService.updateProduct(id, product, images);
        
        return ResponseEntity.ok(toResponse(updatedProduct));
    }

    private void validateRequest(ProductCreateRequest request) {
        if (request.getCategoryId() == null) {
            throw new BusinessException("A categoria é obrigatória.");
        }
    }

    private void validateRequest(ProductUpdateRequest request) {
        if (request.getCategoryId() == null) {
            throw new BusinessException("A categoria é obrigatória.");
        }
    }

    private List<com.atelie.ecommerce.domain.catalog.model.ProductVariant> mapCreateVariantsToDomain(List<ProductCreateRequest.VariantRequest> variantRequests) {
        if (variantRequests == null) return new ArrayList<>();
        
        return variantRequests.stream().map(v -> {
            com.atelie.ecommerce.domain.catalog.model.ProductVariant variant = com.atelie.ecommerce.domain.catalog.model.ProductVariant.builder()
                .id(v.id())
                .sku(v.sku())
                .price(v.price())
                .originalPrice(v.originalPrice())
                .stockQuantity(v.stock() != null ? v.stock() : 0)
                .name(v.name())
                .description(v.description())
                .active(true)
                .color(v.color())
                .size(v.size())
                .imageUrl(v.imageUrl())
                .isMain(v.isMain())
                .weight(v.weight())
                .height(v.height())
                .width(v.width())
                .length(v.length())
                .build();
            
            if (v.media() != null) {
                variant.setMedia(v.media().stream()
                        .map(m -> com.atelie.ecommerce.domain.catalog.model.ProductMedia.builder()
                                .url(m.url())
                                .type(m.type())
                                .isMain(m.isMain())
                                .build())
                        .collect(Collectors.toList()));
                
                v.media().stream()
                        .filter(m -> m.isMain() && !"VIDEO".equals(m.type()))
                        .findFirst()
                        .ifPresent(m -> variant.setImageUrl(m.url()));
            }
            
            return variant;
        }).collect(Collectors.toList());
    }

    private List<com.atelie.ecommerce.domain.catalog.model.ProductVariant> mapUpdateVariantsToDomain(List<ProductUpdateRequest.VariantRequest> variantRequests) {
        if (variantRequests == null) return new ArrayList<>();
        
        return variantRequests.stream().map(v -> {
            com.atelie.ecommerce.domain.catalog.model.ProductVariant variant = com.atelie.ecommerce.domain.catalog.model.ProductVariant.builder()
                .id(v.id())
                .sku(v.sku())
                .price(v.price())
                .originalPrice(v.originalPrice())
                .stockQuantity(v.stock() != null ? v.stock() : 0)
                .name(v.name())
                .description(v.description())
                .active(true)
                .color(v.color())
                .size(v.size())
                .imageUrl(v.imageUrl())
                .isMain(v.isMain())
                .weight(v.weight())
                .height(v.height())
                .width(v.width())
                .length(v.length())
                .build();
            
            if (v.media() != null) {
                variant.setMedia(v.media().stream()
                        .map(m -> com.atelie.ecommerce.domain.catalog.model.ProductMedia.builder()
                                .url(m.url())
                                .type(m.type())
                                .isMain(m.isMain())
                                .build())
                        .collect(Collectors.toList()));
                
                v.media().stream()
                        .filter(m -> m.isMain() && !"VIDEO".equals(m.type()))
                        .findFirst()
                        .ifPresent(m -> variant.setImageUrl(m.url()));
            }
            
            return variant;
        }).collect(Collectors.toList());
    }

    private com.atelie.ecommerce.domain.catalog.model.Product mapCreateRequestToDomain(ProductCreateRequest request) {
        var firstVariant = (request.getVariants() != null && !request.getVariants().isEmpty()) 
            ? request.getVariants().get(0) : null;

        com.atelie.ecommerce.domain.catalog.model.Product product = com.atelie.ecommerce.domain.catalog.model.Product.builder()
            .name(firstVariant != null ? firstVariant.name() : "Produto sem título")
            .description(firstVariant != null ? firstVariant.description() : "")
            .price(firstVariant != null ? firstVariant.price() : BigDecimal.ZERO)
            .originalPrice(firstVariant != null ? firstVariant.originalPrice() : BigDecimal.ZERO)
            .categoryId(request.getCategoryId())
            .active(request.getActive() != null ? request.getActive() : true)
            .weight(firstVariant != null && firstVariant.weight() != null ? firstVariant.weight() : BigDecimal.ZERO)
            .height(firstVariant != null && firstVariant.height() != null ? firstVariant.height() : BigDecimal.ZERO)
            .width(firstVariant != null && firstVariant.width() != null ? firstVariant.width() : BigDecimal.ZERO)
            .length(firstVariant != null && firstVariant.length() != null ? firstVariant.length() : BigDecimal.ZERO)
            .marketplaceIds(request.getMarketplaceIds() != null ? request.getMarketplaceIds() : new ArrayList<>())
            .parentVariantId(request.getParentVariantId())
            .alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
            .variants(mapCreateVariantsToDomain(request.getVariants()))
            .build();
        
        if (firstVariant != null && firstVariant.imageUrl() != null) {
            product.setImageUrl(firstVariant.imageUrl());
        }
        
        return product;
    }

    private com.atelie.ecommerce.domain.catalog.model.Product mapUpdateRequestToDomain(ProductUpdateRequest request) {
        var firstVariant = (request.getVariants() != null && !request.getVariants().isEmpty()) 
            ? request.getVariants().get(0) : null;

        com.atelie.ecommerce.domain.catalog.model.Product product = com.atelie.ecommerce.domain.catalog.model.Product.builder()
            .name(firstVariant != null ? firstVariant.name() : "Produto sem título")
            .description(firstVariant != null ? firstVariant.description() : "")
            .price(firstVariant != null ? firstVariant.price() : BigDecimal.ZERO)
            .originalPrice(firstVariant != null ? firstVariant.originalPrice() : BigDecimal.ZERO)
            .categoryId(request.getCategoryId())
            .active(request.getActive() != null ? request.getActive() : true)
            .weight(firstVariant != null && firstVariant.weight() != null ? firstVariant.weight() : BigDecimal.ZERO)
            .height(firstVariant != null && firstVariant.height() != null ? firstVariant.height() : BigDecimal.ZERO)
            .width(firstVariant != null && firstVariant.width() != null ? firstVariant.width() : BigDecimal.ZERO)
            .length(firstVariant != null && firstVariant.length() != null ? firstVariant.length() : BigDecimal.ZERO)
            .marketplaceIds(request.getMarketplaceIds() != null ? request.getMarketplaceIds() : new ArrayList<>())
            .parentVariantId(request.getParentVariantId())
            .alertEnabled(request.getAlertEnabled() != null ? request.getAlertEnabled() : false)
            .variants(mapUpdateVariantsToDomain(request.getVariants()))
            .build();
        
        if (firstVariant != null && firstVariant.imageUrl() != null) {
            product.setImageUrl(firstVariant.imageUrl());
        }
        
        return product;
    }


    private ProductResponse toResponse(com.atelie.ecommerce.domain.catalog.model.Product product) {
        if (product == null) return null;
        List<String> images = product.getImages() != null ? new ArrayList<>(product.getImages()) : new ArrayList<>();
        
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .originalPrice(product.getOriginalPrice())
                .stockQuantity(product.getStockQuantity())
                .weight(product.getWeight())
                .height(product.getHeight())
                .width(product.getWidth())
                .length(product.getLength())
                .imageUrl(product.getImageUrl())
                .discountPercentage(product.getDiscountPercentage())
                .categoryId(product.getCategoryId())
                .images(images)
                .media(product.getMedia() != null ? product.getMedia().stream()
                        .map(m -> ProductMediaResponse.builder()
                                .url(m.getUrl())
                                .type(m.getType())
                                .isMain(m.isMain())
                                .build())
                        .collect(Collectors.toList()) : new ArrayList<ProductMediaResponse>())
                .variants(product.getVariants() != null ? product.getVariants().stream().map(this::toVariantResponse).collect(Collectors.toList()) : null)
                .marketplaceIds(product.getMarketplaceIds())
                .active(product.getActive())
                .alertEnabled(product.getAlertEnabled())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .slug(product.getSlug())
                .parentVariantId(product.getParentVariantId())
                .build();
    }

    private ProductVariantResponse toVariantResponse(com.atelie.ecommerce.domain.catalog.model.ProductVariant variant) {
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
                .color(variant.getColor())
                .size(variant.getSize())
                .imageUrl(variant.getImageUrl())
                .images(images)
                .media(variant.getMedia() != null ? variant.getMedia().stream()
                        .map(m -> ProductMediaResponse.builder()
                                .url(m.getUrl())
                                .type(m.getType())
                                .isMain(m.isMain())
                                .build())
                        .collect(Collectors.toList()) : new ArrayList<ProductMediaResponse>())
                .active(variant.getActive())
                .weight(variant.getWeight())
                .height(variant.getHeight())
                .width(variant.getWidth())
                .length(variant.getLength())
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
        } catch (com.atelie.ecommerce.api.common.exception.BusinessException e) {
            return ResponseEntity.status(422).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Erro ao processar IA: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Erro ao processar IA: " + e.getMessage()));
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

}
