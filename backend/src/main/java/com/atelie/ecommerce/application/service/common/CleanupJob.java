package com.atelie.ecommerce.application.service.common;

import java.time.LocalDateTime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;

/**
 * Job for routine maintenance and cleanup. Refactored to use Domain Gateways
 * for Clean Architecture compliance.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class CleanupJob {

	private final UserGateway userGateway;
	private final NewsletterGateway newsletterGateway;
	private final DynamicConfigService configService;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	/** Run every hour to cleanup unverified accounts and subscribers. */
	@Scheduled(cron = "0 0 * * * *")
	@Transactional
	public void cleanupUnverified() {
		try {
		String waitTime = configService.get("SECURITY_UNVERIFIED_WAIT_TIME", "24h");
		int hours;
		switch (waitTime) {
			case "48h" :
				hours = 48;
				break;
			case "7d" :
				hours = 24 * 7;
				break;
			case "24h" :
			default :
				hours = 24;
				break;
		}

		LocalDateTime cutoff = LocalDateTime.now().minusHours(hours);
		log.info("Starting cleanup for records created before {} (Wait time: {})", cutoff, waitTime);

    // Cleanup unverified users
    long deletedUsers = userGateway.findAll().stream()
        .filter(unverifiedUser -> !Boolean.TRUE.equals(unverifiedUser.getEmailVerified()) && unverifiedUser.getCreatedAt().isBefore(cutoff))
        .peek(userGateway::delete).count();

    // Cleanup unverified newsletter subscribers
    long deletedSubscribers = newsletterGateway.findAll(org.springframework.data.domain.Pageable.unpaged())
        .getContent().stream()
        .filter(userSession -> !Boolean.TRUE.equals(userSession.getEmailVerified()) && userSession.getSubscribedAt().isBefore(cutoff))
        .peek(userSession -> newsletterGateway.deleteById(userSession.getId())).count();

		if (deletedUsers > 0 || deletedSubscribers > 0) {
			log.info("Cleanup completed: Deleted {} unverified users and {} unverified subscribers.", deletedUsers,
					deletedSubscribers);
		}
		} catch (Exception exception) {
			sendSchedulerFailureAlert("CleanupJob", exception.getMessage());
			throw exception;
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
}
