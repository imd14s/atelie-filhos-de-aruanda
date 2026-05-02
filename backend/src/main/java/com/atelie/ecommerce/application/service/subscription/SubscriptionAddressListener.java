package com.atelie.ecommerce.application.service.subscription;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.common.event.UserAddressChangedEvent;
import com.atelie.ecommerce.infrastructure.persistence.customer.entity.UserAddressEntity;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionAddressHistoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;

@Component
public class SubscriptionAddressListener {

	private static final Logger log = LoggerFactory.getLogger(SubscriptionAddressListener.class);

	private final JpaSubscriptionRepository subscriptionRepository;
	private final JpaUserAddressRepository addressRepository;

	public SubscriptionAddressListener(JpaSubscriptionRepository subscriptionRepository,
			JpaUserAddressRepository addressRepository) {
		this.subscriptionRepository = subscriptionRepository;
		this.addressRepository = addressRepository;
	}

	@Async
	@EventListener
	@Transactional
	public void onUserAddressChanged(UserAddressChangedEvent event) {
		log.info("[SubscriptionAddressListener] Endereço alterado para userId={}, addressId={}, cep={}",
				event.getUserId(), event.getAddressId(), event.getCep());

		List<SubscriptionEntity> activeSubscriptions = subscriptionRepository.findAll().stream()
				.filter(item -> item.getUser().getId().equals(event.getUserId()))
				.filter(item -> "ACTIVE".equals(item.getStatus()))
				.filter(item -> Boolean.TRUE.equals(item.getUseDynamicAddress())).toList();

		for (SubscriptionEntity subscription : activeSubscriptions) {
			try {
				updateSubscriptionAddress(subscription, event.getAddressId());
			} catch (Exception exception) {
				log.error("[SubscriptionAddressListener] Erro ao atualizar endereço da assinatura {}: {}",
						subscription.getId(), exception.getMessage());
			}
		}

		log.info("[SubscriptionAddressListener] {} assinaturas atualizadas", activeSubscriptions.size());
	}

	private void updateSubscriptionAddress(SubscriptionEntity subscription, UUID newAddressId) {
		UserAddressEntity oldAddress = subscription.getShippingAddress();

		if (oldAddress != null && subscription.getDynamicAddressId() != null) {
			SubscriptionAddressHistoryEntity historyEntry = SubscriptionAddressHistoryEntity.builder()
					.id(UUID.randomUUID()).subscriptionId(subscription.getId())
					.addressId(subscription.getDynamicAddressId()).cep(normalizeCep(oldAddress.getZipCode()))
					.street(oldAddress.getStreet()).city(oldAddress.getCity()).state(oldAddress.getState())
					.usedAt(LocalDateTime.now()).isCurrent(false).build();

			addressRepository.findById(subscription.getDynamicAddressId()).ifPresent(addr -> {
				historyEntry.setStreet(addr.getStreet());
				historyEntry.setCity(addr.getCity());
				historyEntry.setState(addr.getState());
			});
		}

		UserAddressEntity newAddress = addressRepository.findById(newAddressId).orElse(null);
		if (newAddress != null) {
			subscription.setShippingAddress(newAddress);
			subscription.setDynamicAddressId(newAddressId);
			subscriptionRepository.save(subscription);
			log.info("[SubscriptionAddressListener] Assinatura {} atualizada para novo endereço {}",
					subscription.getId(), newAddressId);
		}
	}

	private String normalizeCep(String cepCode) {
		if (cepCode == null)
			return "";
		return cepCode.trim().replaceAll("\\D+", "");
	}
}
