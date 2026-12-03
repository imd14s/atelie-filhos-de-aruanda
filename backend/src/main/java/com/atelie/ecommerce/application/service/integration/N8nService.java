package com.atelie.ecommerce.application.service.integration;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;

@Service
public class N8nService {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(N8nService.class);

	private final RestTemplate restTemplate;
	private final DynamicConfigService configService;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	private static final String N8N_URL_KEY = "N8N_WEBHOOK_URL";
	private static final String N8N_ENABLED_KEY = "N8N_Automation_Enabled";

	public N8nService(RestTemplate restTemplate, DynamicConfigService configService) {
		this.restTemplate = restTemplate;
		this.configService = configService;
	}

	public boolean isAutomationEnabled() {
		if (!configService.containsKey(N8N_ENABLED_KEY))
			return false;
		return configService.requireBoolean(N8N_ENABLED_KEY);
	}

	public void sendLowStockAlert(String productName, Integer currentStock, int threshold) {
		if (!isAutomationEnabled())
			return;

		try {
			String webhookUrl = configService.requireString(N8N_URL_KEY);
			Map<String, Object> payload = new HashMap<>();
			payload.put("event", "LOW_STOCK_ALERT");
			payload.put("product", productName);
			payload.put("stock", currentStock);
			payload.put("threshold", threshold);
			payload.put("message", "Produto " + productName + " crítico!");

			restTemplate.postForEntity(webhookUrl, payload, String.class);
			log.info("N8N Alert Sent: Product={} Stock={}", productName, currentStock);
		} catch (Exception exception) {
			log.error("Failed to send N8N alert", exception);
		}

		sendLowStockAlertEmail(productName, currentStock, threshold);
	}

	private void sendLowStockAlertEmail(String productName, Integer currentStock, int threshold) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "LOW_STOCK_ALERT:" + (productName == null ? "NA" : productName);
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P2_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("product_name", productName == null ? "" : productName);
			context.put("current_stock", currentStock == null ? "" : currentStock.toString());
			context.put("threshold", String.valueOf(threshold));
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.LOW_STOCK_ALERT, context);
		} catch (Exception ignored) {
		}
	}
}
