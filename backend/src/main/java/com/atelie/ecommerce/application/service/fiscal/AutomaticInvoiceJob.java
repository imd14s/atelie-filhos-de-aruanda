package com.atelie.ecommerce.application.service.fiscal;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.notification.AlertDeduplicationService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceStatus;
import com.atelie.ecommerce.domain.fiscal.model.MissingFiscalField;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;

/**
 * Emissão automática da NF-e de um pedido pago, executada fora da transação do
 * pagamento. Quando faltam dados ou a Sefaz recusa, a equipe recebe o alerta
 * "falha na emissão de nota fiscal" e pode emitir manualmente pelo pedido.
 */
@Component
public class AutomaticInvoiceJob {

	private static final Logger LOGGER = LoggerFactory.getLogger(AutomaticInvoiceJob.class);

	private final InvoiceDraftService draftService;
	private final InvoiceEmissionService emissionService;
	private final StaffNotificationService staffNotificationService;
	private final AlertDeduplicationService alertDeduplicationService;

	/**
	 * Cria o job.
	 *
	 * @param draftService              preparação do rascunho
	 * @param emissionService           emissão
	 * @param staffNotificationService  alertas para a equipe
	 * @param alertDeduplicationService controle de alertas repetidos
	 */
	public AutomaticInvoiceJob(InvoiceDraftService draftService, InvoiceEmissionService emissionService,
			StaffNotificationService staffNotificationService, AlertDeduplicationService alertDeduplicationService) {
		this.draftService = draftService;
		this.emissionService = emissionService;
		this.staffNotificationService = staffNotificationService;
		this.alertDeduplicationService = alertDeduplicationService;
	}

	/**
	 * Prepara e emite a nota do pedido; nunca lança exceção.
	 *
	 * @param orderId pedido pago
	 */
	public void emitForOrder(UUID orderId) {
		try {
			InvoicePreparation preparation = draftService.prepareForOrder(orderId);
			boolean alreadyIssued = preparation.existingInvoices().stream()
					.anyMatch(invoice -> invoice.status() == FiscalInvoiceStatus.AUTHORIZED
							|| invoice.status() == FiscalInvoiceStatus.PROCESSING);
			if (alreadyIssued) {
				LOGGER.info("Pedido {} já possui NF-e; emissão automática ignorada.", orderId);
				return;
			}
			if (!preparation.settingsMissing().isEmpty() || !preparation.missingFields().isEmpty()) {
				String pending = java.util.stream.Stream
						.concat(preparation.settingsMissing().stream(), preparation.missingFields().stream())
						.map(MissingFiscalField::message).collect(Collectors.joining(" "));
				alert(orderId, "Faltam dados para emitir a nota automaticamente. " + pending
						+ " Complete pelo pedido e emita manualmente.");
				return;
			}
			FiscalInvoice invoice = emissionService.emit(preparation.draft(), null);
			if (invoice.status() != FiscalInvoiceStatus.AUTHORIZED) {
				alert(orderId, "A Sefaz não autorizou a nota " + invoice.invoiceNumber() + ": " + invoice.statusCode()
						+ " - " + invoice.statusMessage());
			}
		} catch (ConflictException exception) {
			LOGGER.info("Emissão automática do pedido {} ignorada: {}", orderId, exception.getMessage());
		} catch (RuntimeException exception) {
			LOGGER.error("Falha na emissão automática da NF-e do pedido {}", orderId, exception);
			alert(orderId, exception.getMessage());
		}
	}

	/**
	 * Envia o alerta de falha na emissão (sem repetir o mesmo alerta em sequência).
	 *
	 * @param orderId pedido
	 * @param reason  motivo
	 */
	private void alert(UUID orderId, String reason) {
		String alertKey = "INVOICE_EMISSION_FAILED:" + orderId;
		if (!alertDeduplicationService.shouldSend(alertKey, AlertDeduplicationService.P1_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			Map<String, Object> context = new HashMap<>();
			context.put("order_id", orderId.toString());
			context.put("reason", reason == null ? "" : reason);
			staffNotificationService.notifyStaff(StaffNotificationType.INVOICE_EMISSION_FAILED, context);
		} catch (RuntimeException exception) {
			LOGGER.warn("Não foi possível enviar o alerta de falha da NF-e: {}", exception.getMessage());
		}
	}
}
