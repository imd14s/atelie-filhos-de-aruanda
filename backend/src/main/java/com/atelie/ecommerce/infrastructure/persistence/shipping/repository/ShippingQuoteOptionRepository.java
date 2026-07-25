package com.atelie.ecommerce.infrastructure.persistence.shipping.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.shipping.entity.ShippingQuoteOptionEntity;

@Repository
public interface ShippingQuoteOptionRepository extends JpaRepository<ShippingQuoteOptionEntity, UUID> {

    List<ShippingQuoteOptionEntity> findByQuoteIdOrderByPriceAsc(UUID quoteId);

    void deleteByQuoteId(UUID quoteId);
}
