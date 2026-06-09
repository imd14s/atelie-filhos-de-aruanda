package com.atelie.ecommerce.api.catalog.product;

import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import org.springframework.web.bind.annotation.RequestPart;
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
 * Main controller for product catalog management. Handles CRUD operations,
 * advanced search, and media management.
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

	private static final Logger log = LoggerFactory.getLogger(ProductController.class);

	private final ProductService productService;
	private final ProductResponseMapper responseMapper;
	private final ProductRequestMapper requestMapper;
	private final ProductAssembler productAssembler;

	public ProductController(ProductService productService, ProductResponseMapper responseMapper,
			ProductRequestMapper requestMapper, ProductAssembler productAssembler) {
		this.productService = productService;
		this.responseMapper = responseMapper;
		this.requestMapper = requestMapper;
		this.productAssembler = productAssembler;
	}

	/**
	 * Lists products with filters for search query, category, and stock.
	 *
	 * @param categoryId
	 *            Optional category ID.
	 * @param q
	 *            Textual search term.
	 * @param stockFilter
	 *            Stock level filter.
	 * @param pageable
	 *            Pagination settings.
	 * @return Page of ProductResponse.
	 */
	@GetMapping
	public ResponseEntity<Page<ProductResponse>> getAll(@RequestParam(required = false) UUID categoryId,
			@RequestParam(value = "q", required = false) String query, @RequestParam(required = false) String stockFilter,
			Pageable pageable) {

		log.debug("Listing products with filters: query={}, categoryId={}, stockFilter={}", query, categoryId, stockFilter);
		return ResponseEntity.ok(productService.searchAndFilterProducts(query, categoryId, stockFilter, pageable)
				.map(responseMapper::toResponse).map(productAssembler::toModel));
	}

	/**
	 * Fetches complete product details by ID.
	 *
	 * @param id
	 *            Product UUID.
	 * @return Product details.
	 */
	@GetMapping("/{id}")
	public ResponseEntity<ProductResponse> getById(@PathVariable("id") UUID entityId) {
		return ResponseEntity.ok(productAssembler.toModel(responseMapper.toResponse(productService.findById(entityId))));
	}

	/**
	 * Fetches complete product details by the public slug of one of its variants.
	 * Powers the storefront URLs (no UUID in the path). Returns the full product
	 * so the client can preselect the variant whose slug matches the URL.
	 *
	 * @param slug
	 *            Public variant slug (e.g. {@code saia-em-cetim-roxa}).
	 * @return Product details.
	 */
	@GetMapping("/slug/{slug}")
	public ResponseEntity<ProductResponse> getBySlug(@PathVariable("slug") String slug) {
		return ResponseEntity.ok(productAssembler.toModel(responseMapper.toResponse(productService.findByVariantSlug(slug))));
	}

	/**
	 * Creates a new product with multipart support for image uploads.
	 *
	 * @param request
	 *            Basic product data (JSON).
	 * @param images
	 *            Optional array of image files.
	 * @return Created product.
	 */
	@PostMapping(consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	public ResponseEntity<ProductResponse> create(@RequestPart("product") @Valid ProductCreateRequest request,
			@RequestPart(value = "images", required = false) MultipartFile[] images) {

		log.info("Starting product creation for category: {}", request.getCategoryId());
		Product product = requestMapper.toDomain(request);
		Product savedProduct = productService.saveProduct(product, images);

		return ResponseEntity.status(HttpStatus.CREATED).body(responseMapper.toResponse(savedProduct));
	}

	/**
	 * Updates an existing product. Accepts both pure JSON and Multipart.
	 *
	 * @param id
	 *            Product UUID.
	 * @param request
	 *            New product data.
	 * @param images
	 *            New image files (optional).
	 * @return Updated product.
	 */
	@PutMapping(value = "/{id}", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	public ResponseEntity<ProductResponse> update(@PathVariable("id") UUID entityId,
			@RequestPart(value = "/product") @Valid ProductUpdateRequest request,
			@RequestPart(value = "images", required = false) MultipartFile[] images) {

		Product product = requestMapper.toDomain(request);
		product.setId(entityId);

		Product updatedProduct = productService.updateProduct(entityId, product, images);

		return ResponseEntity.ok(responseMapper.toResponse(updatedProduct));
	}

	/**
	 * Physically removes a product and its variants from the catalog.
	 *
	 * @param id
	 *            Product UUID.
	 * @return 204 No Content.
	 */
	@DeleteMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	public ResponseEntity<Void> delete(@PathVariable("id") UUID entityId) {
		productService.deleteProduct(entityId);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	public ResponseEntity<ProductResponse> partialUpdate(@PathVariable("id") UUID entityId,
			@RequestBody Map<String, Object> updates) {
		log.info("Partial update for product: {}", entityId);
		Product updatedProduct = productService.patchProduct(entityId, updates);
		return ResponseEntity.ok(responseMapper.toResponse(updatedProduct));
	}

	/**
	 * Activates or deactivates a product for store display. Replaces the old
	 * '/toggle-active' with a RESTful pattern.
	 *
	 * @param id
	 *            Product UUID.
	 * @return 200 OK.
	 */
	@PatchMapping("/{id}/active")
	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	public ResponseEntity<Void> toggleActive(@PathVariable("id") UUID entityId) {
		productService.toggleProductActive(entityId);
		return ResponseEntity.ok().build();
	}

	/**
	 * Enables or disables stock alerts for this product. Replaces the old
	 * '/toggle-alert' with a RESTful pattern.
	 *
	 * @param id
	 *            Product UUID.
	 * @return 200 OK.
	 */
	@PatchMapping("/{id}/alert")
	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	public ResponseEntity<Void> toggleAlert(@PathVariable("id") UUID entityId) {
		productService.toggleAlert(entityId);
		return ResponseEntity.ok().build();
	}

	/**
	 * Performs isolated image upload for later processing.
	 *
	 * @param file
	 *            Image file.
	 * @return Response containing the URL and temporary image ID.
	 */
	@PostMapping("/images")
	@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
	public ResponseEntity<ProductImageResponse> uploadImage(@RequestParam("file") MultipartFile file) {
		return ResponseEntity.status(HttpStatus.CREATED).body(productService.uploadImage(file));
	}
}
