package com.atelie.ecommerce.domain.payment;

import com.atelie.ecommerce.domain.payment.model.PaymentProvider;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Gateway para operações de provedores de pagamento.
 */
public interface PaymentProviderGateway {

    List<PaymentProvider> findAll();

    Optional<PaymentProvider> findById(UUID id);

    PaymentProvider save(PaymentProvider provider);
}
