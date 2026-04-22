package com.atelie.ecommerce.domain.payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.payment.model.PaymentProvider;

/** Gateway para operações de provedores de pagamento. */
public interface PaymentProviderGateway {

	List<PaymentProvider> findAll();

 Optional<PaymentProvider> findById(UUID identifier);

	PaymentProvider saveEntity(PaymentProvider provider);
}
