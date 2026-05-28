package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.AbandonedCartConfigEntity;

@Repository
public interface JpaAbandonedCartConfigRepository extends JpaRepository<AbandonedCartConfigEntity, UUID> {
}
