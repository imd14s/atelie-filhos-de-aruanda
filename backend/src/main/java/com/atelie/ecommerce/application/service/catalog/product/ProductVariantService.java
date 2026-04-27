package com.atelie.ecommerce.application.service.catalog.product;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.catalog.product.CreateVariantRequest;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;

/**
 * Service para gestão de variantes de produtos. Responsável pela criação,
 * listagem e regras de negócio específicas de variantes (SKU, GTIN, Estoque).
 */
@Service
@RequiredArgsConstructor
public class ProductVariantService {

	private final JpaProductRepository productRepository;
	private final JpaProductVariantRepository variantRepository;
	private final GtinGeneratorService gtinGenerator;
	private final InventoryService inventoryService;
	private final ProductPersistenceMapper persistenceMapper;
	private final SecurityValidator securityValidator;

	/**
	 * Cria uma nova variante para um produto existente. Gera SKU e GTIN
	 * automaticamente se não fornecidos.
	 *
	 * @param productId
	 *            ID do produto pai.
	 * @param request
	 *            Dados da nova variante.
	 * @return Modelo de domínio da variante criada.
	 */
	@Transactional
	public ProductVariant create(UUID productId, CreateVariantRequest request) {
		// Validações de segurança (Hardening)
		securityValidator.validateField("Variant SKU", request.sku(), true, true, true);
		securityValidator.validateField("Variant GTIN", request.gtin(), false, true, false);
		securityValidator.validateField("Variant Color", request.color(), true, true, false);
		securityValidator.validateField("Variant Size", request.size(), true, true, false);

		ProductEntity product = productRepository.findById(productId)
				.orElseThrow(() -> new NotFoundException("Produto pai não encontrado"));

		String variantSku = (request.sku() == null || request.sku().isBlank())
				? "SKU-" + product.getId().toString().substring(0, 8).toUpperCase() + "-"
						+ UUID.randomUUID().toString().substring(0, 4)
				: request.sku();

		if (variantRepository.existsBySku(variantSku)) {
			if (request.sku() != null && !request.sku().isBlank()) {
				throw new ConflictException("SKU já existe: " + variantSku);
			}
			variantSku = "SKU-" + product.getId().toString().substring(0, 8).toUpperCase() + "-"
					+ UUID.randomUUID().toString().substring(0, 4);
		}

		String gtin = (request.gtin() == null || request.gtin().isBlank())
				? gtinGenerator.generateInternalEan13()
				: request.gtin();

		Integer stock = request.initialStock() != null ? request.initialStock() : 0;

		BigDecimal price = (request.price() != null && request.price().compareTo(BigDecimal.ZERO) > 0)
				? request.price()
				: product.getPrice();

		ProductVariantEntity variant = ProductVariantEntity.builder()
				.product(product)
				.sku(variantSku)
				.gtin(gtin)
				.price(price)
				.stock(stock)
				.color(request.color())
				.size(request.size())
				.active(true)
				.build();

		ProductVariantEntity saved = variantRepository.save(variant);

		if (stock > 0) {
			inventoryService.addMovement(saved.getId(), MovementType.IN, stock, "Estoque inicial da variante",
					"ProductVariantService");
		}

		return persistenceMapper.toDomainVariant(saved);
	}

	/**
	 * Lista todas as variantes vinculadas a um produto.
	 *
	 * @param productId
	 *            ID do produto.
	 * @param pageable
	 *            Informação de paginação.
	 * @return Página de modelos de domínio das variantes.
	 */
	@Transactional(readOnly = true)
	public Page<ProductVariant> listByProduct(UUID productId, Pageable pageable) {
		return persistenceMapper.toDomainVariantsPage(variantRepository.findByProductId(productId, pageable));
	}

	/**
	 * Busca e filtra variantes globalmente (para uso no catálogo).
	 *
	 * @param query
	 *            Termo de busca (nome ou SKU).
	 * @param categoryId
	 *            ID da categoria.
	 * @param stockFilter
	 *            Filtro de estoque.
	 * @param pageable
	 *            Paginação.
	 * @return Página de variantes filtradas.
	 */
	@Transactional(readOnly = true)
	public Page<ProductVariant> searchAndFilterVariants(String query, UUID categoryId, String stockFilter,
			Pageable pageable) {
		return persistenceMapper.toDomainVariantsPage(variantRepository.findAll(
				com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantSpecification
						.filterVariants(query, categoryId, stockFilter),
				pageable));
	}
}
