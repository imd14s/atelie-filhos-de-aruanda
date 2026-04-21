package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailSignatureEntity;

@Repository
public interface JpaEmailSignatureRepository extends JpaRepository<EmailSignatureEntity, UUID> {
}
