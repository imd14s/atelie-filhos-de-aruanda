package com.atelie.ecommerce.application.scheduler;

import java.time.OffsetDateTime;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

@Component
@Slf4j
public class DocumentRetentionScheduler {

	private final OrderRepository orderRepository;
	private final MediaStorageProvider storageProvider;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public DocumentRetentionScheduler(OrderRepository orderRepository, MediaStorageProvider storageProvider) {
		this.orderRepository = orderRepository;
		this.storageProvider = storageProvider;
	}

	/**
	 * Executa todo dia às 03:00 AM e apaga as etiquetas de envio expiradas. A nota
	 * fiscal do pedido é preservada.
	 */
	@Scheduled(cron = "0 0 3 * * *")
	@Transactional
	public void cleanupExpiredDocuments() {
		log.info("Iniciando limpeza programada de documentos expirados...");

		List<Order> expiredOrders = orderRepository.findOrdersWithExpiredDocuments(OffsetDateTime.now());

		for (Order order : expiredOrders) {
			try {
				deleteFileIfPresent(order.getLabelUrlMe());
				deleteFileIfPresent(order.getLabelUrlCustom());
				// A NF-e não entra na limpeza: o XML autorizado fica em fiscal_invoices e
				// precisa ser guardado pelo prazo legal; o link do pedido aponta para ele.

				order.setLabelUrlMe(null);
				order.setLabelUrlCustom(null);
				order.setDocumentExpiryDate(null);

				orderRepository.save(order);
				log.info("Documentos limpos para o pedido: {}", order.getId());
            } catch (Exception exception) {
                log.error("Erro ao limpar documentos do pedido {}", order.getId(), exception);
				sendSchedulerFailureAlert("DocumentRetentionScheduler", exception.getMessage());
			}
		}
	}

	private void sendSchedulerFailureAlert(String jobName, String reason) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "SCHEDULER_FAILURE:" + jobName;
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P2_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("job_name", jobName);
			context.put("reason", reason == null ? "" : reason);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.SCHEDULER_FAILURE, context);
		} catch (Exception ignored) {
		}
	}

	private void deleteFileIfPresent(String fileUrl) {
		if (fileUrl != null) {
			String publicId = storageProvider.extractPublicId(fileUrl);
			storageProvider.deleteByPublicId(publicId);
		}
	}
}
