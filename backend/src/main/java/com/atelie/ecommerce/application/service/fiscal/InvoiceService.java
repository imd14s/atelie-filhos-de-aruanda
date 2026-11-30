package com.atelie.ecommerce.application.service.fiscal;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class InvoiceService {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(InvoiceService.class);

	private final FiscalProviderFactory factory;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public InvoiceService(FiscalProviderFactory factory) {
		this.factory = factory;
	}

	public void emitInvoiceForOrder(UUID orderId) {
		factory.getActiveProvider().ifPresentOrElse(provider -> {
			log.info("Solicitando emissão de nota via {}", provider.getProviderName());
			try {
				String reference = provider.emitInvoice(orderId);
				log.info("Requisição enviada com sucesso. Referência: {}", reference);
				// Aqui poderíamos salvar a referência no banco se necessário
        } catch (Exception exception) {
            log.error("Erro ao emitir nota via {}", provider.getProviderName(), exception);
			sendInvoiceEmissionFailedAlert(orderId, exception.getMessage());
        }
		}, () -> log.warn("Nenhum provedor fiscal ativo encontrado. Emissão de NF-e ignorada."));
	}

	private void sendInvoiceEmissionFailedAlert(UUID orderId, String reason) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "INVOICE_EMISSION_FAILED:" + (orderId == null ? "NA" : orderId.toString());
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P1_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("order_id", orderId == null ? "" : orderId.toString());
			context.put("reason", reason == null ? "" : reason);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.INVOICE_EMISSION_FAILED, context);
		} catch (Exception ignored) {
		}
	}
}
