package com.atelie.ecommerce.infrastructure.persistence.promotion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.promotion.model.Promotion;
import com.atelie.ecommerce.domain.promotion.model.PromotionItem;
import com.atelie.ecommerce.domain.promotion.repository.PromotionRepository;

/**
 * Adaptador de persistência das promoções. Converte entre o modelo de domínio
 * e as entidades JPA sem vazar detalhes de infraestrutura para a aplicação.
 */
@Component
@RequiredArgsConstructor
public class PromotionRepositoryAdapter implements PromotionRepository {

	private final JpaPromotionRepository promotionJpaRepository;
	private final JpaPromotionItemRepository itemJpaRepository;

	@Override
	public List<Promotion> findAllOrdered() {
		return promotionJpaRepository.findAllByOrderByPositionAsc().stream().map(this::toDomainPromotion).toList();
	}

	@Override
	public Optional<Promotion> findById(UUID promotionId) {
		return promotionJpaRepository.findById(promotionId).map(this::toDomainPromotion);
	}

	@Override
	public Optional<Promotion> findBySlug(String slug) {
		return promotionJpaRepository.findBySlug(slug).map(this::toDomainPromotion);
	}

	@Override
	public Promotion save(Promotion promotion) {
		return toDomainPromotion(promotionJpaRepository.save(toEntity(promotion)));
	}

	@Override
	public void saveAll(List<Promotion> promotions) {
		promotionJpaRepository.saveAll(promotions.stream().map(this::toEntity).toList());
	}

	@Override
	public void delete(Promotion promotion) {
		promotionJpaRepository.deleteById(promotion.getId());
	}

	@Override
	public List<PromotionItem> findItemsByPromotionId(UUID promotionId) {
		return itemJpaRepository.findByPromotionIdOrderByPositionAsc(promotionId).stream()
				.map(entity -> toDomainItem(entity)).toList();
	}

	@Override
	public void deleteItemsByPromotionId(UUID promotionId) {
		itemJpaRepository.deleteByPromotionId(promotionId);
	}

	@Override
	public void saveItems(List<PromotionItem> items) {
		itemJpaRepository.saveAll(items.stream().map(this::toEntity).toList());
	}

	/**
	 * Converte uma entidade de promoção para o modelo de domínio.
	 *
	 * @param entity
	 *            Entidade persistida.
	 * @return Promoção de domínio.
	 */
	private Promotion toDomainPromotion(PromotionEntity entity) {
		Promotion promotion = new Promotion();
		promotion.setId(entity.getId());
		promotion.setName(entity.getName());
		promotion.setSlug(entity.getSlug());
		promotion.setPosition(entity.getPosition());
		promotion.setCreatedAt(entity.getCreatedAt());
		promotion.setUpdatedAt(entity.getUpdatedAt());
		return promotion;
	}

	/**
	 * Converte uma promoção de domínio para entidade JPA.
	 *
	 * @param promotion
	 *            Promoção de domínio.
	 * @return Entidade pronta para persistência.
	 */
	private PromotionEntity toEntity(Promotion promotion) {
		PromotionEntity entity = new PromotionEntity();
		entity.setId(promotion.getId());
		entity.setName(promotion.getName());
		entity.setSlug(promotion.getSlug());
		entity.setPosition(promotion.getPosition());
		entity.setCreatedAt(promotion.getCreatedAt());
		entity.setUpdatedAt(promotion.getUpdatedAt());
		return entity;
	}

	/**
	 * Converte uma entidade de item para o modelo de domínio.
	 *
	 * @param entity
	 *            Entidade persistida.
	 * @return Item de domínio.
	 */
	private PromotionItem toDomainItem(PromotionItemEntity entity) {
		PromotionItem item = new PromotionItem();
		item.setId(entity.getId());
		item.setPromotionId(entity.getPromotionId());
		item.setVariantId(entity.getVariantId());
		item.setPosition(entity.getPosition());
		item.setCreatedAt(entity.getCreatedAt());
		return item;
	}

	/**
	 * Converte um item de domínio para entidade JPA.
	 *
	 * @param item
	 *            Item de domínio.
	 * @return Entidade pronta para persistência.
	 */
	private PromotionItemEntity toEntity(PromotionItem item) {
		PromotionItemEntity entity = new PromotionItemEntity();
		entity.setId(item.getId());
		entity.setPromotionId(item.getPromotionId());
		entity.setVariantId(item.getVariantId());
		entity.setPosition(item.getPosition());
		entity.setCreatedAt(item.getCreatedAt());
		return entity;
	}
}
