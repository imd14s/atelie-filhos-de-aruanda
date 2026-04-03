package com.atelie.ecommerce.domain.catalog.gateway;

import com.atelie.ecommerce.domain.catalog.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Interface de Gateway para persistência de Produtos.
 */
public interface ProductGateway {

    Product save(Product product);

    List<Product> findAllById(List<UUID> ids);

    // Método de suporte para a fase de transição (uso de entidades)
    // TODO: Remover após refatoração completa para modelos de domínio puro
    com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity save(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity entity);

    Optional<Product> findById(UUID id);

    Optional<com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity> findEntityById(UUID id);

    Optional<com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity> findByIdWithLock(UUID id);

    void delete(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity entity);

    void deleteById(UUID id);

    boolean existsById(UUID id);

    Page<Product> findAll(Pageable pageable);

    Page<Product> findByActiveTrue(Pageable pageable);

    Page<Product> fullTextSearch(String query, Pageable pageable);

    Page<Product> findByCategory_Id(UUID categoryId, Pageable pageable);

    Page<Product> findByMarketplaces_CodeAndActiveTrue(String code, Pageable pageable);

    Page<Product> findByMarketplaces_CodeAndCategory_IdAndActiveTrue(String code, UUID categoryId, Pageable pageable);

    Page<Product> searchAndFilter(String searchTerm, UUID categoryId, BigDecimal minPrice, BigDecimal maxPrice, Boolean active, Pageable pageable);

    long count();
}
