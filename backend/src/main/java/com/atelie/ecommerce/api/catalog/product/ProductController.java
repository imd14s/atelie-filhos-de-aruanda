package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.api.catalog.product.dto.ProductCreateRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductUpdateRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductResponse;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductRequestMapper;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;

import java.util.Map;
import java.util.UUID;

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
    private final ProductResponseMapper responseMapper;
    private final ProductRequestMapper requestMapper;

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
            return ResponseEntity.ok(responseMapper.toResponse(productService.findBySlug(slug)));
        }

        return ResponseEntity.ok(productService.searchAndFilterProducts(q, categoryId, marketplace, stockFilter, pageable)
                .map(responseMapper::toResponse));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ProductResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(responseMapper.toResponse(productService.findById(id)));
    }

    @PostMapping(consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Transactional
    public ResponseEntity<ProductResponse> create(
            @RequestPart("product") ProductCreateRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {

        validateRequest(request);

        Product product = requestMapper.toDomain(request);
        Product savedProduct = productService.saveProduct(product, images);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(responseMapper.toResponse(savedProduct));
    }

    @PutMapping(value = "/{id}", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Transactional
    public ResponseEntity<ProductResponse> update(
            @PathVariable UUID id,
            @RequestPart("product") ProductUpdateRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {
        
        validateRequest(request);

        Product product = requestMapper.toDomain(request);
        product.setId(id);

        Product updatedProduct = productService.updateProduct(id, product, images);
        
        return ResponseEntity.ok(responseMapper.toResponse(updatedProduct));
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
}
