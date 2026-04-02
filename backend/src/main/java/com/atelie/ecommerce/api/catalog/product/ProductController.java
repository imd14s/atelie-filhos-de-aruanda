package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.api.catalog.product.dto.ProductCreateRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductUpdateRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductResponse;
import com.atelie.ecommerce.api.catalog.product.dto.ProductVariantResponse;
import com.atelie.ecommerce.api.catalog.product.dto.ProductMediaResponse;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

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

        Product product = mapCreateRequestToDomain(request);
        Product savedProduct = productService.saveProduct(product, images);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(savedProduct));
    }

    @PutMapping(value = "/{id}", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Transactional
    public ResponseEntity<ProductResponse> update(
            @PathVariable UUID id,
            @RequestPart("product") ProductUpdateRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {
        
        validateRequest(request);

        Product product = mapUpdateRequestToDomain(request);
        product.setId(id);

        Product updatedProduct = productService.updateProduct(id, product, images);
        
        return ResponseEntity.ok(toResponse(updatedProduct));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/toggle-active")
    @Transactional
    public ResponseEntity<Void> toggleActive(@PathVariable UUID id) {
        productService.toggleProductActive(id);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{id}/toggle-alert")
    @Transactional
    public ResponseEntity<Void> toggleAlert(@PathVariable UUID id) {
        productService.toggleAlert(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/upload-image")
    public ResponseEntity<?> uploadImage(@RequestParam("file") MultipartFile file) {
        Map<String, Object> result = productService.uploadImage(file);
        return ResponseEntity.ok(result);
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

    private Product mapCreateRequestToDomain(ProductCreateRequest request) {
        var firstVariant = (request.getVariants() != null && !request.getVariants().isEmpty()) 
            ? request.getVariants().get(0) : null;

        return Product.builder()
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
            .imageUrl(firstVariant != null ? firstVariant.imageUrl() : null)
            .build();
    }

    private Product mapUpdateRequestToDomain(ProductUpdateRequest request) {
        var firstVariant = (request.getVariants() != null && !request.getVariants().isEmpty()) 
            ? request.getVariants().get(0) : null;

        return Product.builder()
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
            .imageUrl(firstVariant != null ? firstVariant.imageUrl() : null)
            .build();
    }

    private List<ProductVariant> mapCreateVariantsToDomain(List<ProductCreateRequest.VariantRequest> variantRequests) {
        if (variantRequests == null) return new ArrayList<>();
        return variantRequests.stream().map(v -> ProductVariant.builder()
            .id(v.id())
            .sku(v.sku())
            .name(v.name())
            .description(v.description())
            .price(v.price())
            .originalPrice(v.originalPrice())
            .stockQuantity(v.stock())
            .weight(v.weight())
            .height(v.height())
            .width(v.width())
            .length(v.length())
            .color(v.color())
            .size(v.size())
            .imageUrl(v.imageUrl())
            .isMain(v.isMain())
            .media(v.media() != null ? v.media().stream()
                .map(m -> ProductMedia.builder()
                    .url(m.url())
                    .type(m.type())
                    .isMain(m.isMain())
                    .build())
                .collect(Collectors.toList()) : new ArrayList<>())
            .build()).collect(Collectors.toList());
    }

    private List<ProductVariant> mapUpdateVariantsToDomain(List<ProductUpdateRequest.VariantRequest> variantRequests) {
        if (variantRequests == null) return new ArrayList<>();
        return variantRequests.stream().map(v -> ProductVariant.builder()
            .id(v.id())
            .sku(v.sku())
            .name(v.name())
            .description(v.description())
            .price(v.price())
            .originalPrice(v.originalPrice())
            .stockQuantity(v.stock())
            .weight(v.weight())
            .height(v.height())
            .width(v.width())
            .length(v.length())
            .color(v.color())
            .size(v.size())
            .imageUrl(v.imageUrl())
            .isMain(v.isMain())
            .media(v.media() != null ? v.media().stream()
                .map(m -> ProductMedia.builder()
                    .url(m.url())
                    .type(m.type())
                    .isMain(m.isMain())
                    .build())
                .collect(Collectors.toList()) : new ArrayList<>())
            .build()).collect(Collectors.toList());
    }

    private ProductResponse toResponse(Product product) {
        if (product == null) return null;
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
            .images(product.getImages() != null ? new ArrayList<>(product.getImages()) : new ArrayList<>())
            .media(product.getMedia() != null ? product.getMedia().stream()
                .map(m -> ProductMediaResponse.builder()
                    .url(m.getUrl())
                    .type(m.getType())
                    .isMain(m.isMain())
                    .build())
                .collect(Collectors.toList()) : new ArrayList<>())
            .variants(product.getVariants() != null ? product.getVariants().stream()
                .map(v -> ProductVariantResponse.builder()
                    .id(v.getId())
                    .sku(v.getSku())
                    .name(v.getName())
                    .price(v.getPrice())
                    .stockQuantity(v.getStockQuantity())
                    .imageUrl(v.getImageUrl())
                    .isMain(v.getIsMain())
                    .media(v.getMedia() != null ? v.getMedia().stream()
                        .map(m -> ProductMediaResponse.builder()
                            .url(m.getUrl())
                            .type(m.getType())
                            .isMain(m.isMain())
                            .build())
                        .collect(Collectors.toList()) : new ArrayList<>())
                    .build())
                .collect(Collectors.toList()) : new ArrayList<>())
            .build();
    }
}
