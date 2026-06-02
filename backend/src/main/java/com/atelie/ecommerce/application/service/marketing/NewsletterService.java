package com.atelie.ecommerce.application.service.marketing;

import java.util.NoSuchElementException;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;

/**
 * Service for managing newsletter subscriptions. Decoupled from infrastructure
 * using Gateways.
 */
@Service
@RequiredArgsConstructor
public class NewsletterService {
	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(NewsletterService.class);

	private final NewsletterGateway newsletterGateway;
	private final CommunicationService communicationService;
	private final UserGateway userGateway;
	private final AuditService auditService;

	/**
	 * Subscribes a given email to the newsletter.
	 *
	 * @param email
	 *            The email to subscribe.
	 */
	@Transactional
	public void subscribe(String email) {
		log.info("[NewsletterService] Processando inscrição para: {}", PiiMaskingUtil.maskEmail(email));
		// 1. Synchronize in the User domain model
		User user = userGateway.findByEmail(email).orElse(null);
		String subscriberName = user != null ? user.getName() : "Subscriber";
		if (user != null) {
			log.debug("[NewsletterService] Usuário encontrado. Atualizando flag subscribedNewsletter=true");
			user.setSubscribedNewsletter(true);
			userGateway.save(user);
		} else {
			log.warn("[NewsletterService] Usuário não encontrado no domínio para o email: {}", PiiMaskingUtil.maskEmail(email));
		}

		// 2. Ensure registration as NewsletterSubscriber
		NewsletterSubscriber subscriber = newsletterGateway.findByEmail(email).orElseGet(() -> {
			log.debug("[NewsletterService] Criando novo registro de assinante para: {}", PiiMaskingUtil.maskEmail(email));
			return NewsletterSubscriber.builder().email(email).active(true).emailVerified(true)
					.verificationToken(UUID.randomUUID().toString()).build();
		});

		subscriber.setActive(true);
		newsletterGateway.save(subscriber);
		log.info("[NewsletterService] Inscrição salva com sucesso para: {}", PiiMaskingUtil.maskEmail(email));

		// 3. Schedule welcome automation
		try {
			var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext
					.forNewsletter(subscriberName != null ? subscriberName : "Assinante");
			communicationService.sendAutomation(AutomationType.NEWSLETTER_CONFIRM, email, emailContext);
        } catch (Exception exception) {
            log.error("Error sending welcome email to {}: {}", PiiMaskingUtil.maskEmail(email), exception.getMessage());
        }
	}

	/**
	 * Verifies a newsletter subscription token.
	 *
	 * @param token
	 *            The verification token.
	 * @return Status message.
	 */
	@Transactional
	public String verify(String token) {
		NewsletterSubscriber subscriber = newsletterGateway.findByVerificationToken(token)
				.orElseThrow(() -> new NoSuchElementException("Invalid or expired token."));

		if (Boolean.TRUE.equals(subscriber.getEmailVerified())) {
			return "Email already verified.";
		}

		subscriber.setEmailVerified(true);
		subscriber.setActive(true);
		newsletterGateway.save(subscriber);
		return "Subscription successfully confirmed!";
	}

	/**
	 * Unsubscribes a user from the newsletter using a token.
	 *
	 * @param token
	 *            The verification token.
	 * @return Status message.
	 */
	@Transactional
	public String unsubscribe(String token) {
		NewsletterSubscriber subscriber = newsletterGateway.findByVerificationToken(token)
				.orElseThrow(() -> new NoSuchElementException("Subscription not found."));

		if (Boolean.FALSE.equals(subscriber.getActive())) {
			return "Your subscription was already cancelled.";
		}

		subscriber.setActive(false);
		newsletterGateway.save(subscriber);
		return "Subscription successfully cancelled.";
	}

	/**
	 * Unsubscribes the authenticated user from the newsletter.
	 *
	 * @param email
	 *            The authenticated user's email.
	 * @return Status message.
	 */
	@Transactional
	public String unsubscribeByEmail(String email) {
		NewsletterSubscriber subscriber = newsletterGateway.findByEmail(email)
				.orElseThrow(() -> new NoSuchElementException("Subscription not found."));

		if (Boolean.FALSE.equals(subscriber.getActive())) {
			return "Your subscription was already cancelled.";
		}

		subscriber.setActive(false);
		newsletterGateway.save(subscriber);

		// Also update user flag
		User user = userGateway.findByEmail(email).orElse(null);
		if (user != null) {
			user.setSubscribedNewsletter(false);
			userGateway.save(user);
		}

		return "Subscription successfully cancelled.";
	}

	/**
	 * Checks if a user is subscribed to the newsletter.
	 *
	 * @param email
	 *            The user's email.
	 * @return true if subscribed, false otherwise.
	 */
	@Transactional(readOnly = true)
	public boolean isSubscribed(String email) {
		return newsletterGateway.findByEmail(email)
				.map(subscriber -> Boolean.TRUE.equals(subscriber.getActive()))
				.orElse(false);
	}

	/**
	 * Retrieves all newsletter subscribers with pagination.
	 *
	 * @param pageable
	 *            Pagination settings.
	 * @return Page of subscribers.
	 */
	@Transactional(readOnly = true)
	public Page<NewsletterSubscriber> getAllSubscribers(Pageable pageable) {
		return newsletterGateway.findAll(pageable);
	}

	/**
	 * Deletes a newsletter subscriber record by ID.
	 *
	 * @param id
	 *            UUID of the subscriber.
	 */
	@Transactional
	public void deleteSubscriber(UUID subscriberId, UserPrincipal principal) {
		if (!newsletterGateway.existsById(subscriberId)) {
			throw new NoSuchElementException("Subscriber not found.");
		}
		newsletterGateway.deleteById(subscriberId);

		auditService.log(AuditAction.DELETE, AuditResource.MARKETING, subscriberId.toString(),
				"Inscrito de newsletter removido via painel administrativo", principal);
	}
}
