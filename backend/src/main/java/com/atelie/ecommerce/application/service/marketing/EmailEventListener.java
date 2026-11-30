package com.atelie.ecommerce.application.service.marketing;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.marketing.event.EmailCreatedEvent;
import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;

/**
 * Listener for EmailCreatedEvent. Implements the Push (Event-Driven) logic for
 * email delivery.
 *
 * <p>
 * Uses TransactionalEventListener to ensure the DB record is persisted before
 * attempting delivery in an async thread.
 */
@Component
public class EmailEventListener {

	private static final Logger log = LoggerFactory.getLogger(EmailEventListener.class);

	private final EmailQueueGateway emailQueueGateway;
	private final EmailService emailService;
	private final EmailCampaignService campaignService;
	private final TaskScheduler taskScheduler;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public EmailEventListener(EmailQueueGateway emailQueueGateway, EmailService emailService,
			EmailCampaignService campaignService, TaskScheduler taskScheduler) {
		this.emailQueueGateway = emailQueueGateway;
		this.emailService = emailService;
		this.campaignService = campaignService;
		this.taskScheduler = taskScheduler;
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onEmailCreated(EmailCreatedEvent event) {
		processDelivery(event.emailId());
	}

	/**
	 * Internal method to handle the delivery logic. Can be called by the event
	 * listener or scheduled retries.
	 */
	public void processDelivery(UUID emailId) {
		log.debug("Processing delivery for email: {}", emailId);

		emailQueueGateway.findById(emailId).ifPresent(email -> {
			if (email.getStatus() == EmailQueue.EmailStatus.SENT || email.getStatus() == EmailQueue.EmailStatus.FAILED) {
				return;
			}

			try {
				email.setLastAttemptAt(LocalDateTime.now());
				emailService.sendEmail(email);

				email.setStatus(EmailQueue.EmailStatus.SENT);
				email.setSentAt(LocalDateTime.now());

				if (email.getCampaignId() != null) {
					campaignService.updateCampaignProgress(email.getCampaignId());
				}

				emailQueueGateway.save(email);
				log.info("Email {} sent successfully to {}", emailId, PiiMaskingUtil.maskEmail(email.getRecipient()));

			} catch (Exception exception) {
				handleFailure(email, exception.getMessage());
			}
		});
	}

	private void handleFailure(EmailQueue email, String errorMessage) {
		log.error("Failed to send email {}: {}", email.getId(), errorMessage);

		email.setRetryCount(email.getRetryCount() + 1);
		email.setLastError(errorMessage);

		if (email.getRetryCount() >= 3) {
			email.setStatus(EmailQueue.EmailStatus.FAILED);
			emailQueueGateway.save(email);
			sendEmailDeliveryFailedAlert(email, errorMessage);
		} else {
			email.setStatus(EmailQueue.EmailStatus.PENDING);
			emailQueueGateway.save(email);

			// Schedule a retry using TaskScheduler (Zero Polling)
			// Incremental delay: 5min, 15min, etc.
			long delaySeconds = email.getRetryCount() * 300L;
			log.info("Scheduling retry for email {} in {} seconds", email.getId(), delaySeconds);

			taskScheduler.schedule(() -> processDelivery(email.getId()), Instant.now().plusSeconds(delaySeconds));
		}
	}

	private void sendEmailDeliveryFailedAlert(EmailQueue email, String errorMessage) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "EMAIL_DELIVERY_FAILED:" + (email.getId() == null ? "NA" : email.getId().toString());
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P1_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("recipient_masked", com.atelie.ecommerce.core.util.PiiMaskingUtil.maskEmail(email.getRecipient()));
			context.put("subject", email.getSubject() == null ? "" : email.getSubject());
			context.put("last_error", errorMessage == null ? "" : errorMessage);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.EMAIL_DELIVERY_FAILED, context);
		} catch (Exception ignored) {
		}
	}
}
