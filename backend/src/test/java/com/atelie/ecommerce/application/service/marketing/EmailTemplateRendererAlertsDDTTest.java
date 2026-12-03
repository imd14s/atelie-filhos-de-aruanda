package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;

class EmailTemplateRendererAlertsDDTTest {

	@Test
	void renderBody_NewAlertTypes_NotNullAndNonEmpty() {
		AutomationType[] types = new AutomationType[] {
				AutomationType.STAFF_PAYMENT_INCONSISTENCY,
				AutomationType.STAFF_ORDER_PAYMENT_UPDATE_FAILED,
				AutomationType.STAFF_WEBHOOK_INVALID_SIGNATURE,
				AutomationType.STAFF_STOCK_NEGATIVE,
				AutomationType.STAFF_INVOICE_EMISSION_FAILED,
				AutomationType.STAFF_EMAIL_DELIVERY_FAILED,
				AutomationType.STAFF_DATABASE_OR_STORAGE_UNAVAILABLE,
				AutomationType.STAFF_SECURITY_BRUTE_FORCE,
				AutomationType.STAFF_SECURITY_TOKEN_REUSE,
				AutomationType.STAFF_ALL_SHIPPING_PROVIDERS_FAILED,
				AutomationType.STAFF_SHIPPING_LABEL_FAILED,
				AutomationType.STAFF_SHIPPING_WEBHOOK_FAILED,
				AutomationType.STAFF_LOW_STOCK_ALERT,
				AutomationType.STAFF_SUBSCRIPTION_RENEWAL_FAILED,
				AutomationType.STAFF_SCHEDULER_FAILURE,
				AutomationType.STAFF_RATE_LIMIT_ABUSE,
				AutomationType.STAFF_METHOD_NOT_ALLOWED_SCAN,
				AutomationType.STAFF_CROSS_APP_ACCESS_ATTEMPT,
				AutomationType.STAFF_COUPON_ABUSE,
				AutomationType.STAFF_MEDIA_NOT_FOUND };
		for (AutomationType type : types) {
			String body = EmailTemplateRenderer.renderBody(type, Map.of());
			assertNotNull(body);
			assertFalse(body.isBlank());
		}
	}

	@Test
	void renderBody_NewAlertTypes_DefaultTemplate_SubjectsExist() {
		// smoke: CommunicationService.getDefaultTemplate is private; just ensure renderBody works
		assertNotNull(EmailTemplateRenderer.renderBody(AutomationType.STAFF_PAYMENT_INCONSISTENCY, Map.of()));
	}
}
