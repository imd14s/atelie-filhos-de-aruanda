package com.atelie.ecommerce.application.service.notification;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.notification.repository.StaffNotificationRepository;

@Service
@RequiredArgsConstructor
public class StaffNotificationService {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StaffNotificationService.class);

	private final StaffNotificationRepository repository;
	private final UserRepository userRepository;
	private final CommunicationService communicationService;

	public void notifyStaff(StaffNotificationType type, EmailContext context) {
		log.info("Processando notificação de staff para evento: {}", type);

		List<StaffNotificationConfig> configs = repository.findByEventTypeAndEnabled(type, true);

		AutomationType automationType = mapToAutomationType(type);
		if (automationType == null) {
			log.warn("Tipo de automação não encontrado para o evento de staff: {}", type);
			return;
		}

		for (StaffNotificationConfig config : configs) {
			userRepository.findById(config.getUserId()).ifPresent(user -> {
				String recipientEmail = user.getEmail();
				log.debug("Enviando alerta de staff para: {}", PiiMaskingUtil.maskEmail(recipientEmail));
				communicationService.sendAutomation(automationType, recipientEmail, context);
			});
		}
	}

	/**
	 * Sends a staff notification using a raw context map. Allows
	 * additional keys such as {@code order_items} to be passed for
	 * richer email templates.
	 *
	 * @param type    staff notification event type
	 * @param context context map (supports all keys used by {@link CommunicationService})
	 */
	public void notifyStaff(StaffNotificationType type, Map<String, Object> context) {
		log.info("Processando notificação de staff para evento: {} (map context)", type);

		List<StaffNotificationConfig> configs = repository.findByEventTypeAndEnabled(type, true);

		AutomationType automationType = mapToAutomationType(type);
		if (automationType == null) {
			log.warn("Tipo de automação não encontrado para o evento de staff: {}", type);
			return;
		}

		for (StaffNotificationConfig config : configs) {
			userRepository.findById(config.getUserId()).ifPresent(user -> {
				String recipientEmail = user.getEmail();
				log.debug("Enviando alerta de staff para: {}", PiiMaskingUtil.maskEmail(recipientEmail));
				communicationService.sendAutomation(automationType, recipientEmail, context);
			});
		}
	}

	@Transactional
	public void updateConfigs(UUID userId, List<StaffNotificationConfig> newConfigs) {
		for (StaffNotificationConfig config : newConfigs) {
			StaffNotificationConfig existing = repository.findByUserIdAndEventType(userId, config.getEventType())
					.orElseGet(() -> StaffNotificationConfig.builder().id(UUID.randomUUID()).userId(userId)
							.eventType(config.getEventType()).build());

			existing.setEnabled(config.isEnabled());
			repository.save(existing);
		}
	}

	@Transactional(readOnly = true)
	public List<StaffNotificationConfig> getConfigsByUserId(UUID userId) {
		return repository.findByUserId(userId);
	}

	private AutomationType mapToAutomationType(StaffNotificationType type) {
		return switch (type) {
		case ORDER_PLACED -> AutomationType.STAFF_ORDER_PLACED;
		case ORDER_CANCELLED -> AutomationType.STAFF_ORDER_CANCELLED;
		case ORDER_PAYMENT_CONFIRMED -> AutomationType.STAFF_ORDER_PAYMENT_CONFIRMED;
		case ORDER_SHIPPED -> AutomationType.STAFF_ORDER_SHIPPED;
		case ORDER_OUT_FOR_DELIVERY -> AutomationType.STAFF_ORDER_OUT_FOR_DELIVERY;
		case ORDER_DELIVERED -> AutomationType.STAFF_ORDER_DELIVERED;
		case NEW_BLOG_COMMENT -> AutomationType.STAFF_BLOG_COMMENT;
		case NEW_PRODUCT_REVIEW -> AutomationType.STAFF_PRODUCT_REVIEW;
		case NEW_CONTACT_MESSAGE -> AutomationType.ADMIN_NEW_CONTACT;
		// P1
		case PAYMENT_INCONSISTENCY -> AutomationType.STAFF_PAYMENT_INCONSISTENCY;
		case ORDER_PAYMENT_UPDATE_FAILED -> AutomationType.STAFF_ORDER_PAYMENT_UPDATE_FAILED;
		case WEBHOOK_INVALID_SIGNATURE -> AutomationType.STAFF_WEBHOOK_INVALID_SIGNATURE;
		case STOCK_NEGATIVE -> AutomationType.STAFF_STOCK_NEGATIVE;
		case INVOICE_EMISSION_FAILED -> AutomationType.STAFF_INVOICE_EMISSION_FAILED;
		case EMAIL_DELIVERY_FAILED -> AutomationType.STAFF_EMAIL_DELIVERY_FAILED;
		case DATABASE_OR_STORAGE_UNAVAILABLE -> AutomationType.STAFF_DATABASE_OR_STORAGE_UNAVAILABLE;
		case SECURITY_BRUTE_FORCE -> AutomationType.STAFF_SECURITY_BRUTE_FORCE;
		case SECURITY_TOKEN_REUSE -> AutomationType.STAFF_SECURITY_TOKEN_REUSE;
		// P2
		case ALL_SHIPPING_PROVIDERS_FAILED -> AutomationType.STAFF_ALL_SHIPPING_PROVIDERS_FAILED;
		case SHIPPING_LABEL_FAILED -> AutomationType.STAFF_SHIPPING_LABEL_FAILED;
		case SHIPPING_WEBHOOK_FAILED -> AutomationType.STAFF_SHIPPING_WEBHOOK_FAILED;
		case LOW_STOCK_ALERT -> AutomationType.STAFF_LOW_STOCK_ALERT;
		case SUBSCRIPTION_RENEWAL_FAILED -> AutomationType.STAFF_SUBSCRIPTION_RENEWAL_FAILED;
		case SCHEDULER_FAILURE -> AutomationType.STAFF_SCHEDULER_FAILURE;
		case RATE_LIMIT_ABUSE -> AutomationType.STAFF_RATE_LIMIT_ABUSE;
		// P3
		case METHOD_NOT_ALLOWED_SCAN -> AutomationType.STAFF_METHOD_NOT_ALLOWED_SCAN;
		case CROSS_APP_ACCESS_ATTEMPT -> AutomationType.STAFF_CROSS_APP_ACCESS_ATTEMPT;
		case COUPON_ABUSE -> AutomationType.STAFF_COUPON_ABUSE;
		case MEDIA_NOT_FOUND -> AutomationType.STAFF_MEDIA_NOT_FOUND;
		};
	}
}
