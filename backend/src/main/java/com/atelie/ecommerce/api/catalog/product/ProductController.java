package com.atelie.ecommerce.api.catalog.product;

import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.api.catalog.product.dto.ProductImageResponse;
import com.atelie.ecommerce.api.catalog.product.dto.ProductCreateRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductUpdateRequest;
import com.atelie.ecommerce.api.catalog.product.dto.ProductResponse;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductRequestMapper;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

/**
 * Controller principal para gestão do catálogo de produtos.
 * Realiza operações CRUD, busca avançada e gestão de mídias.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ProductResponseMapper responseMapper;
    private final ProductRequestMapper requestMapper;

    /**
     * Lista produtos com filtros de pesquisa, categoria, marketplace e estoque.
     * 
     * @param categoryId ID opcional da categoria.
     * @param q Termo de busca textual.
     * @param marketplace Código do marketplace.
     * @param stockFilter Filtro de nível de estoque.
     * @param pageable Configurações de paginação.
     * @return Página de ProductResponse.
     */
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<Page<ProductResponse>> getAll(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String marketplace,
            @RequestParam(required = false) String stockFilter,
            Pageable pageable) {

        log.debug("Listando produtos com filtros: q={}, categoryId={}, marketplace={}, stockFilter={}", q, categoryId, marketplace, stockFilter);
        return ResponseEntity.ok(productService.searchAndFilterProducts(q, categoryId, marketplace, stockFilter, pageable)
                .map(responseMapper::toResponse));
    }

    /**
     * Busca os detalhes completos de um produto pelo ID.
     * 
     * @param id UUID do produto.
     * @return Detalhes do produto.
     */
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ProductResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(responseMapper.toResponse(productService.findById(id)));
    }

    /**
     * Cria um novo produto com suporte a upload de imagens via Multipart.
     * 
     * @param request Dados básicos do produto (JSON).
     * @param images Array opcional de arquivos de imagem.
     * @return Produto criado.
     */
    @PostMapping(consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductResponse> create(
            @RequestPart("product") @Valid ProductCreateRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {

        log.info("Iniciando criação de produto para categoria: {}", request.getCategoryId());
        Product product = requestMapper.toDomain(request);
        Product savedProduct = productService.saveProduct(product, images);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(responseMapper.toResponse(savedProduct));
    }

    /**
     * Atualiza um produto existente. Aceita tanto JSON puro quanto Multipart.
     * 
     * @param id UUID do produto.
     * @param request Novos dados do produto.
     * @param images Novos arquivos de imagem (opcional).
     * @return Produto atualizado.
     */
    @PutMapping(value = "/{id}", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductResponse> update(
            @PathVariable UUID id,
            @RequestPart(value = "product") @Valid ProductUpdateRequest request,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {
        
        Product product = requestMapper.toDomain(request);
        product.setId(id);

        Product updatedProduct = productService.updateProduct(id, product, images);
        
        return ResponseEntity.ok(responseMapper.toResponse(updatedProduct));
    }

    /**
     * Remove fisicamente um produto e suas variantes do catálogo.
     * 
     * @param id UUID do produto.
     * @return 204 No Content.
     */
    @DeleteMapping("/{id}")
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Ativa ou desativa um produto para exibição na loja.
     * Substitui o antigo '/toggle-active' por um padrão RESTful.
     * 
     * @param id UUID do produto.
     * @return 200 OK.
     */
    @PatchMapping("/{id}/active")
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> toggleActive(@PathVariable UUID id) {
        productService.toggleProductActive(id);
        return ResponseEntity.ok().build();
    }

    /**
     * Habilita ou desabilita alertas de estoque para este produto.
     * Substitui o antigo '/toggle-alert' por um padrão RESTful.
     * 
     * @param id UUID do produto.
     * @return 200 OK.
     */
    @PatchMapping("/{id}/alert")
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> toggleAlert(@PathVariable UUID id) {
        productService.toggleAlert(id);
        return ResponseEntity.ok().build();
    }

    /**
     * Realiza o upload isolado de uma imagem para processamento posterior.
     * 
     * @param file Arquivo de imagem.
     * @return Mapa contendo a URL e o ID temporário da imagem.
     */
    @PostMapping("/upload-image")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductImageResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(productService.uploadImage(file));
    }
}
