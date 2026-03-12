package com.atelie.ecommerce.infrastructure.persistence.shipping;

import com.atelie.ecommerce.infrastructure.persistence.shipping.entity.ShippingProviderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaShippingProviderRepository extends JpaRepository<ShippingProviderEntity, UUID> {
    Optional<ShippingProviderEntity> findByName(String name);
}
