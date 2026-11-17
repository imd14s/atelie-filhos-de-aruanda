package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.marketing.gateway.CouponStripGateway;
import com.atelie.ecommerce.domain.marketing.model.CouponStrip;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponStripEntity;

/**
 * Adaptador de persistencia da faixa de cupom. Traduz o modelo de dominio
 * {@link CouponStrip} para a entidade JPA {@link CouponStripEntity} e mantem a
 * semantica de configuracao unica (singleton).
 */
@Component
@RequiredArgsConstructor
public class CouponStripPersistenceGateway implements CouponStripGateway {

	private final JpaCouponStripRepository repository;

	@Override
	public Optional<CouponStrip> findFirst() {
		return repository.findAll().stream().findFirst().map(this::toDomain);
	}

	@Override
	public CouponStrip save(CouponStrip couponStrip) {
		return toDomain(repository.save(toEntity(couponStrip)));
	}

	@Override
	public void deleteAll() {
		repository.deleteAllInBatch();
	}

	private CouponStrip toDomain(CouponStripEntity entity) {
		CouponStrip couponStrip = new CouponStrip();
		couponStrip.setId(entity.getId());
		couponStrip.setEnabled(entity.getEnabled());
		couponStrip.setCouponId(entity.getCouponId());
		couponStrip.setCreatedAt(entity.getCreatedAt());
		couponStrip.setUpdatedAt(entity.getUpdatedAt());
		return couponStrip;
	}

	private CouponStripEntity toEntity(CouponStrip couponStrip) {
		CouponStripEntity entity = new CouponStripEntity();
		entity.setId(couponStrip.getId());
		entity.setEnabled(couponStrip.getEnabled());
		entity.setCouponId(couponStrip.getCouponId());
		entity.setCreatedAt(couponStrip.getCreatedAt());
		entity.setUpdatedAt(couponStrip.getUpdatedAt());
		return entity;
	}
}
