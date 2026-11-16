package com.atelie.ecommerce.infrastructure.persistence.home;

import java.util.ArrayList;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.catalog.model.HomeHighlight;
import com.atelie.ecommerce.domain.catalog.repository.HomeHighlightRepository;

/**
 * Adaptador de persistencia dos destaques da Home. Traduz o modelo de dominio
 * {@link HomeHighlight} para a entidade JPA {@link HomeHighlightEntity}.
 */
@Component
@RequiredArgsConstructor
public class HomeHighlightRepositoryAdapter implements HomeHighlightRepository {

	private final JpaHomeHighlightRepository jpaRepository;

	@Override
	public List<HomeHighlight> findAllOrdered() {
		return jpaRepository.findAllByOrderByPositionAsc().stream().map(entity -> {
			HomeHighlight highlight = new HomeHighlight();
			highlight.setId(entity.getId());
			highlight.setVariantId(entity.getVariantId());
			highlight.setPosition(entity.getPosition());
			highlight.setCreatedAt(entity.getCreatedAt());
			return highlight;
		}).toList();
	}

	@Override
	public void deleteAll() {
		jpaRepository.deleteAllInBatch();
	}

	@Override
	public void saveAll(List<HomeHighlight> highlights) {
		List<HomeHighlightEntity> entities = new ArrayList<>();
		for (HomeHighlight highlight : highlights) {
			entities.add(toEntity(highlight));
		}
		jpaRepository.saveAll(entities);
	}

	private HomeHighlightEntity toEntity(HomeHighlight highlight) {
		HomeHighlightEntity entity = new HomeHighlightEntity();
		entity.setId(highlight.getId());
		entity.setVariantId(highlight.getVariantId());
		entity.setPosition(highlight.getPosition());
		entity.setCreatedAt(highlight.getCreatedAt());
		return entity;
	}
}
