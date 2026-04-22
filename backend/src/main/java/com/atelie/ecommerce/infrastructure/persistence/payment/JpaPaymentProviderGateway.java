package com.atelie.ecommerce.infrastructure.persistence.payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.payment.PaymentProviderGateway;
import com.atelie.ecommerce.domain.payment.model.InstallmentConfig;
import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity;

/** Implementação JPA do gateway de provedores de pagamento. */
@Component
@RequiredArgsConstructor
public class JpaPaymentProviderGateway implements PaymentProviderGateway {

	private final JpaPaymentProviderRepository repository;

	@Override
	public List<PaymentProvider> findAll() {
		return repository.findAll().stream().map(this::toDomain).collect(Collectors.toList());
	}

	@Override
	public Optional<PaymentProvider> findById(UUID providerId) {
		return repository.findById(providerId).map(this::toDomain);
	}

	@Override
	public PaymentProvider saveEntity(PaymentProvider provider) {
		PaymentProviderEntity entity = repository.findById(provider.getId()).orElseGet(PaymentProviderEntity::new);

		if (provider.getName() != null)
			entity.setName(provider.getName());
		entity.setEnabled(provider.isEnabled());

		if (provider.getInstallments() != null) {
			java.util.Map<String, Object> instMap = new java.util.HashMap<>();
			instMap.put("enabled", provider.getInstallments().enabled());
			instMap.put("maxInstallments", provider.getInstallments().maxInstallments());
			instMap.put("freeInstallments", provider.getInstallments().freeInstallments());
			instMap.put("minInstallmentAmount", provider.getInstallments().minInstallmentAmount());
			instMap.put("interestRate", provider.getInstallments().interestRate());
			entity.setInstallments(instMap);
		}

		return toDomain(repository.save(entity));
	}

	private PaymentProvider toDomain(PaymentProviderEntity entity) {

		java.util.Map<String, Object> instMap = entity.getInstallments();
		InstallmentConfig installments = null;
		if (instMap != null) {
			installments = new InstallmentConfig(instMap.get("enabled") != null && (Boolean) instMap.get("enabled"),
					instMap.get("maxInstallments") != null ? (Integer) instMap.get("maxInstallments") : 0,
					instMap.get("freeInstallments") != null ? (Integer) instMap.get("freeInstallments") : 0,
					mapToBigDecimal(instMap.get("minInstallmentAmount")), mapToBigDecimal(instMap.get("interestRate")));
		}

		return PaymentProvider.builder().id(entity.getId()).name(entity.getName())
				.enabled(entity.getEnabled() != null && entity.getEnabled()).installments(installments)
				.createdAt(entity.getCreatedAt()).updatedAt(entity.getUpdatedAt()).build();
	}

	private java.math.BigDecimal mapToBigDecimal(Object value) {
		if (value == null)
			return java.math.BigDecimal.ZERO;
		if (value instanceof java.math.BigDecimal bigDecimalValue)
			return bigDecimalValue;
		if (value instanceof Number numberValue)
			return java.math.BigDecimal.valueOf(numberValue.doubleValue());
		if (value instanceof String stringValue)
			return new java.math.BigDecimal(stringValue);
		return java.math.BigDecimal.ZERO;
	}
}
