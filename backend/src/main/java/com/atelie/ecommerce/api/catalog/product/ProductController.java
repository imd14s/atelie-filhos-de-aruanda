package com.atelie.ecommerce.api.catalog.product;

import java.util.Map;
import java.util.UUID;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.atelie.ecommerce.api.catalog.product.hateoas.ProductAssembler;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductRequestMapper;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.dto.catalog.product.ProductCreateRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;
import com.atelie.ecommerce.application.dto.catalog.product.ProductUpdateRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductImageResponse;



/**
 * Main controller for product catalog management.
 * Handles CRUD operations, advanced search, and media management.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ProductResponseMapper responseMapper;
    private final ProductRequestMapper requestMapper;
    private final ProductAssembler productAssembler;

/**
     * Lists products with filters for search query, category, and stock.
     * 
     * @param categoryId Optional category ID.
     * @param q Textual search term.
     * @param stockFilter Stock level filter.
     * @param pageable Pagination settings.
     * @return Page of ProductResponse.
     */
    @GetMapping
    public ResponseEntity<Page<ProductResponse>> getAll(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String stockFilter,
            Pageable pageable) {

        log.debug("Listing products with filters: q={}, categoryId={}, stockFilter={}", q, categoryId, stockFilter);
        return ResponseEntity.ok(productService.searchAndFilterProducts(q, categoryId, stockFilter, pageable)
                .map(responseMapper::toResponse)
                .map(productAssembler::toModel));
    }

    /**
     * Fetches complete product details by ID.
     * 
     * @param id Product UUID.
     * @return Product details.
     */
@GetMapping("/{id}")
public ResponseEntity<ProductResponse> getById(@PathVariable UUID entityId) {
    return ResponseEntity.ok(productAssembler.toModel(responseMapper.toResponse(productService.findById(id))));
}

    /**
     * Creates a new product with multipart support for image uploads.
     * 
     * @param request Basic product data (JSON).
     * @param images Optional array of image files.
     * @return Created product.
     */
    @PostMapping(consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    public ResponseEntity<ProductResponse> create(
            @RequestPart("product") @Valid ProductCreateRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {

        log.info("Starting product creation for category: {}", request.getCategoryId());
        Product product = requestMapper.toDomain(request);
        Product savedProduct = productService.saveProduct(product, images);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(responseMapper.toResponse(savedProduct));
    }

    /**
     * Updates an existing product. Accepts both pure JSON and Multipart.
     * 
     * @param id Product UUID.
     * @param request New product data.
     * @param images New image files (optional).
     * @return Updated product.
     */
    @PutMapping(value = "/{id}", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    public ResponseEntity<ProductResponse> update(
            @PathVariable UUID entityId,
            @RequestPart(value = "product") @Valid ProductUpdateRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {
        
        Product product = requestMapper.toDomain(request);
        product.setId(id);

        Product updatedProduct = productService.updateProduct(id, product, images);
        
        return ResponseEntity.ok(responseMapper.toResponse(updatedProduct));
    }

    /**
     * Physically removes a product and its variants from the catalog.
     * 
     * @param id Product UUID.
     * @return 204 No Content.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    public ResponseEntity<Void> delete(@PathVariable UUID entityId) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    public ResponseEntity<ProductResponse> partialUpdate(
            @PathVariable UUID entityId,
            @RequestBody Map<String, Object> updates) {
        log.info("Partial update for product: {}", id);
        Product updatedProduct = productService.patchProduct(id, updates);
        return ResponseEntity.ok(responseMapper.toResponse(updatedProduct));
    }

    /**
     * Activates or deactivates a product for store display.
     * Replaces the old '/toggle-active' with a RESTful pattern.
     * 
     * @param id Product UUID.
     * @return 200 OK.
     */
    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    public ResponseEntity<Void> toggleActive(@PathVariable UUID entityId) {
        productService.toggleProductActive(id);
        return ResponseEntity.ok().build();
    }

    /**
     * Enables or disables stock alerts for this product.
     * Replaces the old '/toggle-alert' with a RESTful pattern.
     * 
     * @param id Product UUID.
     * @return 200 OK.
     */
    @PatchMapping("/{id}/alert")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    public ResponseEntity<Void> toggleAlert(@PathVariable UUID entityId) {
        productService.toggleAlert(id);
        return ResponseEntity.ok().build();
    }

    /**
     * Performs isolated image upload for later processing.
     * 
     * @param file Image file.
     * @return Response containing the URL and temporary image ID.
     */
    @PostMapping("/images")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    public ResponseEntity<ProductImageResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.uploadImage(file));
    }
}
