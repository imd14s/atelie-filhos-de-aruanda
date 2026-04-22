package com.atelie.ecommerce.infrastructure.persistence.payment;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity;

@Repository
public interface JpaPaymentProviderRepository extends JpaRepository<PaymentProviderEntity, UUID> {
}
