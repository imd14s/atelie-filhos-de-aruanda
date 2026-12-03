package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.ManualSaleGateway;
import com.atelie.ecommerce.domain.finance.model.ManualSale;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.ManualSaleEntity;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SalesOriginEntity;

/**
 * Adaptador JPA das vendas manuais.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ManualSalePersistenceAdapter implements ManualSaleGateway {

	private final JpaManualSaleRepository repository;
	private final JpaSalesOriginRepository originRepository;

	@Override
	public Page<ManualSale> search(LocalDate startDate, LocalDate endDate, UUID originId, String query,
			Pageable pageable) {
		return repository.findAll(ManualSaleSpecification.withFilters(startDate, endDate, originId, query), pageable)
				.map(this::toDomain);
	}

	@Override
	public Optional<ManualSale> findById(UUID id) {
		return repository.findById(id).map(this::toDomain);
	}

	@Override
	public List<ManualSale> findByDateBetween(LocalDate startDate, LocalDate endDate) {
		return repository.findBySaleDateBetweenOrderBySaleDateAsc(startDate, endDate).stream().map(this::toDomain)
				.toList();
	}

	@Override
	@Transactional
	public ManualSale save(ManualSale sale) {
		ManualSaleEntity entity = sale.id() == null ? new ManualSaleEntity() : repository.findById(sale.id())
				.orElseThrow(() -> new NotFoundException("Venda manual não encontrada"));

		SalesOriginEntity origin = originRepository.findById(sale.originId())
				.orElseThrow(() -> new NotFoundException("Origem da venda não encontrada"));

		entity.setSaleDate(sale.saleDate());
		entity.setQuantity(sale.quantity());
		entity.setVariantId(sale.variantId());
		entity.setProductTitle(sale.productTitle());
		entity.setProductSku(sale.productSku());
		entity.setVariantLabel(sale.variantLabel());
		entity.setProductImageUrl(sale.productImageUrl());
		entity.setUnitPrice(sale.unitPrice());
		entity.setGrossValue(sale.grossValue());
		entity.setOrigin(origin);
		entity.setMarginPercent(sale.marginPercent());
		entity.setEstimatedProfit(sale.estimatedProfit());
		entity.setAffectsStock(sale.affectsStock());
		entity.setStockApplied(sale.stockApplied());
		entity.setNotes(sale.notes());
		if (entity.getCreatedBy() == null) {
			entity.setCreatedBy(sale.createdBy());
		}
		return toDomain(repository.save(entity));
	}

	@Override
	@Transactional
	public void deleteById(UUID id) {
		repository.deleteById(id);
	}

	@Override
	public boolean existsByOriginId(UUID originId) {
		return repository.existsByOriginId(originId);
	}

	/**
	 * Converte a entidade JPA para o modelo de domínio.
	 *
	 * @param entity entidade persistida
	 * @return venda manual de domínio
	 */
	private ManualSale toDomain(ManualSaleEntity entity) {
		SalesOriginEntity origin = entity.getOrigin();
		return new ManualSale(entity.getSaleId(), entity.getSaleDate(), entity.getQuantity(), entity.getVariantId(),
				entity.getProductTitle(), entity.getProductSku(), entity.getVariantLabel(),
				entity.getProductImageUrl(), entity.getUnitPrice(), entity.getGrossValue(), origin.getOriginId(),
				origin.getName(), entity.getMarginPercent(), entity.getEstimatedProfit(),
				Boolean.TRUE.equals(entity.getAffectsStock()), Boolean.TRUE.equals(entity.getStockApplied()),
				entity.getNotes(), entity.getCreatedBy(), entity.getCreatedAt());
	}
}
