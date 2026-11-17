package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponStripEntity;

/**
 * Repositorio JPA da faixa de cupom. A faixa e uma configuracao unica: o
 * servico de aplicacao garante que exista no maximo uma linha gravada.
 */
@Repository
public interface JpaCouponStripRepository extends JpaRepository<CouponStripEntity, UUID> {
}
