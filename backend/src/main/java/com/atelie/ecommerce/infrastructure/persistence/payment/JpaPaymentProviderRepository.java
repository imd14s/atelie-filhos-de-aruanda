package com.atelie.ecommerce.infrastructure.persistence.payment;

import com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface JpaPaymentProviderRepository extends JpaRepository<PaymentProviderEntity, UUID> {
}
