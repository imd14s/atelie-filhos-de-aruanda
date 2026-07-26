package com.atelie.ecommerce.infrastructure.persistence.shipping.repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.shipping.entity.ShippingQuoteEntity;

@Repository
public interface ShippingQuoteRepository extends JpaRepository<ShippingQuoteEntity, UUID> {

    Optional<ShippingQuoteEntity> findById(UUID id);

    @Query("SELECT q FROM ShippingQuoteEntity q WHERE q.id = :id AND q.expiresAt > :cutoff")
    Optional<ShippingQuoteEntity> findByIdAndNotExpired(@Param("id") UUID id, @Param("cutoff") OffsetDateTime cutoff);

    void deleteByExpiresAtBefore(OffsetDateTime cutoff);
}
