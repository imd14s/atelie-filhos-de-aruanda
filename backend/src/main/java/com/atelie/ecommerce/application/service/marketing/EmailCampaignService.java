package com.atelie.ecommerce.application.service.marketing;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.marketing.gateway.EmailCampaignGateway;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;

@Service
@RequiredArgsConstructor
public class EmailCampaignService {

	private final EmailCampaignGateway campaignGateway;
	private final EmailQueueService emailQueueService;
	private final NewsletterGateway newsletterGateway;
	private final JpaProductFavoriteRepository productFavoriteRepository;
	private final UserGateway userGateway;
	private final EmailSignatureService signatureService;
	private final DynamicConfigService configService;
	private final com.atelie.ecommerce.domain.media.MediaCleanupRegistrar mediaCleanupRegistrar;

	@Transactional
	public EmailCampaign createCampaign(EmailCampaign campaign) {
		campaign.setStatus(EmailCampaign.CampaignStatus.PENDING);
		return campaignGateway.save(campaign);
	}

	@Transactional
	public EmailCampaign updateCampaign(UUID campaignId, EmailCampaign campaignData) {
		EmailCampaign existing = campaignGateway.findById(campaignId)
				.orElseThrow(() -> new IllegalArgumentException("Campanha não encontrada"));

		if (existing.getStatus() == EmailCampaign.CampaignStatus.SENDING
				|| existing.getStatus() == EmailCampaign.CampaignStatus.COMPLETED) {
			throw new IllegalStateException("Não é possível editar uma campanha em envio ou concluída.");
		}

		existing.setName(campaignData.getName());
		existing.setSubject(campaignData.getSubject());
		existing.setAudience(campaignData.getAudience());
		existing.setContent(campaignData.getContent());
		existing.setPreheader(campaignData.getPreheader());
		existing.setSignatureId(campaignData.getSignatureId());

		return campaignGateway.save(existing);
	}

	@Transactional
	public void deleteCampaign(UUID campaignId) {
		EmailCampaign campaign = campaignGateway.findById(campaignId)
				.orElseThrow(() -> new IllegalArgumentException("Campanha não encontrada"));

		// Remove pending emails from queue to prevent sending deleted campaign emails
		List<EmailQueue> pendingEmails = emailQueueService.findByCampaignIdAndStatus(campaignId,
				EmailQueue.EmailStatus.PENDING);
		emailQueueService.deleteAll(pendingEmails);

		// Mídias incrustadas no corpo HTML da campanha ficam órfãs sem isto.
		java.util.Set<String> mediaUrls = com.atelie.ecommerce.domain.media.RichTextMediaCollector
				.collect(campaign.getContent());

		campaignGateway.deleteById(campaignId);

		// Cleanup após o commit — evita flush prematuro do Hibernate.
		mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
	}

	@Transactional
	public void cancelCampaign(UUID campaignId) {
		EmailCampaign existing = campaignGateway.findById(campaignId)
				.orElseThrow(() -> new IllegalArgumentException("Campanha não encontrada"));

		if (existing.getStatus() != EmailCampaign.CampaignStatus.SENDING) {
			throw new IllegalStateException("Apenas campanhas em envio podem ser canceladas.");
		}

		List<EmailQueue> pendingEmails = emailQueueService.findByCampaignIdAndStatus(campaignId,
				EmailQueue.EmailStatus.PENDING);
		for (EmailQueue emailItem : pendingEmails) {
			emailItem.setStatus(EmailQueue.EmailStatus.FAILED);
			emailQueueService.save(emailItem);
		}

		existing.setStatus(EmailCampaign.CampaignStatus.FAILED);
		campaignGateway.save(existing);
	}

	@Transactional
	public void startCampaign(UUID campaignId) {
		EmailCampaign campaign = campaignGateway.findById(campaignId)
				.orElseThrow(() -> new IllegalArgumentException("Campanha não encontrada"));

		if (campaign.getStatus() != EmailCampaign.CampaignStatus.PENDING) {
			throw new IllegalStateException("Apenas campanhas pendentes podem ser iniciadas");
		}

		List<RecipientInfo> recipients = fetchRecipients(campaign.getAudience());

		campaign.setTotalRecipients(recipients.size());
		campaign.setStatus(EmailCampaign.CampaignStatus.SENDING);
		campaignGateway.save(campaign);

		// Fetch signature if present
		String signatureHtml = "";
		if (campaign.getSignatureId() != null) {
			try {
				EmailSignature signature = signatureService.findById(campaign.getSignatureId());
				signatureHtml = signatureService.generateHtml(signature);
			} catch (Exception exception) {
				// Ignore if signature not found
			}
		}

		String finalContent = campaign.getContent();
		if (!signatureHtml.isEmpty()) {
			finalContent += "<br><br>" + signatureHtml;
		}

		String frontendUrl = configService.requireString("app.frontend-url");

		// Enqueue emails
		for (RecipientInfo recipient : recipients) {
			EmailQueue email = new EmailQueue();
			email.setRecipient(recipient.email());
			email.setSubject(campaign.getSubject());
			email.setPreheader(campaign.getPreheader());

			String customContent = finalContent;
			if (!"no-token".equals(recipient.token())) {
				String unsubscribeUrl = frontendUrl + "/unsubscribe?token=" + recipient.token();
				customContent += "<br><hr style=\"border:none;border-top:1px solid #eaeaea;margin:20px 0;\" />"
						+ "<p style=\"font-size:11px;color:#888;text-align:center;font-family:sans-serif;\">"
						+ "Não quer mais receber estes e-mails? " + "<a href=\"" + unsubscribeUrl
						+ "\" style=\"color:#666;text-decoration:underline;\">Clique aqui para cancelar sua inscrição</a>.</p>";
			}

			email.setContent(customContent);
			email.setCampaignId(campaignId);
			email.setType("CAMPAIGN");
			email.setStatus(EmailQueue.EmailStatus.PENDING);
			emailQueueService.save(email);
		}
	}

	public EmailCampaign getCampaignStatus(UUID campaignId) {
		return campaignGateway.findById(campaignId)
				.orElseThrow(() -> new IllegalArgumentException("Campanha não encontrada"));
	}

	public List<EmailCampaign> listAll() {
		return campaignGateway.findAll();
	}

	public Page<EmailCampaign> listAll(Pageable pageable) {
		return campaignGateway.findAll(pageable);
	}

	private record RecipientInfo(String email, String token) {
	}

	private List<RecipientInfo> fetchRecipients(String audience) {
    if ("NEWSLETTER_SUBSCRIBERS".equals(audience)) {
      return newsletterGateway.findAll(Pageable.unpaged()).getContent().stream()
          .filter(newsletterSubscriber -> Boolean.TRUE.equals(newsletterSubscriber.getEmailVerified()))
          .map(newsletterSubscriber -> new RecipientInfo(newsletterSubscriber.getEmail(), newsletterSubscriber.getVerificationToken()))
					.collect(Collectors.toList());
    } else if ("ALL_CUSTOMERS".equals(audience)) {
      return userGateway.findAll().stream()
          .filter(customerUser -> "CUSTOMER".equals(customerUser.getRole().name()) && Boolean.TRUE.equals(customerUser.getEmailVerified()))
          .map(customerUser -> new RecipientInfo(customerUser.getEmail(), "no-token")).collect(Collectors.toList());
		} else if (audience.startsWith("PRODUCT:")) {
			try {
				UUID productId = UUID.fromString(audience.substring(8));
				return productFavoriteRepository.findByProductId(productId).stream()
                    .map(favorite -> new RecipientInfo(favorite.getUser().getEmail(), "no-token"))
						.collect(Collectors.toList());
			} catch (Exception exception) {
				return List.of();
			}
		}
		return List.of();
	}

	@Transactional
	public void sendManualMessage(String subject, String content, String audience) {
		sendManualMessage(subject, content, null, audience);
	}

	/**
	 * Creates a system campaign and enqueues one e-mail per recipient of the audience.
	 *
	 * @param subject   final subject
	 * @param content   final body HTML
	 * @param preheader final inbox preview text (blank = extracted from the body)
	 * @param audience  audience key (e.g. PRODUCT:{id}, NEWSLETTER_SUBSCRIBERS)
	 */
	@Transactional
	public void sendManualMessage(String subject, String content, String preheader, String audience) {
		EmailCampaign systemCampaign = new EmailCampaign();
		systemCampaign.setName("AUTO: " + subject);
		systemCampaign.setSubject(subject);
		systemCampaign.setContent(content);
		systemCampaign.setPreheader(preheader);
		systemCampaign.setAudience(audience);
		systemCampaign.setStatus(EmailCampaign.CampaignStatus.SENDING);

		EmailCampaign saved = campaignGateway.save(systemCampaign);

		List<RecipientInfo> recipients = fetchRecipients(audience);
		saved.setTotalRecipients(recipients.size());
		campaignGateway.save(saved);

		String frontendUrl = configService.get("FRONTEND_URL", "http://localhost:5173");

		for (RecipientInfo recipient : recipients) {
			EmailQueue email = new EmailQueue();
			email.setRecipient(recipient.email());
			email.setSubject(subject);
			email.setPreheader(preheader);

			String customContent = content;
			if (!"no-token".equals(recipient.token())) {
				String unsubscribeUrl = frontendUrl + "/unsubscribe?token=" + recipient.token();
				customContent += "<br><p style='font-size:11px;color:#888;'>Para sair: <a href='" + unsubscribeUrl
						+ "'>clique aqui</a></p>";
			}

			email.setContent(customContent);
			email.setCampaignId(saved.getId());
			email.setType("AUTOMATION");
			email.setStatus(EmailQueue.EmailStatus.PENDING);
			emailQueueService.save(email);
		}
	}

	@Transactional
	public void updateCampaignProgress(UUID campaignId) {
		campaignGateway.findById(campaignId).ifPresent(campaign -> {
			long totalSent = emailQueueService.countByCampaignIdAndStatus(campaignId, EmailQueue.EmailStatus.SENT);
			campaign.setSentCount((int) totalSent);

			if (totalSent >= campaign.getTotalRecipients()) {
				campaign.setStatus(EmailCampaign.CampaignStatus.COMPLETED);
			}
			campaignGateway.save(campaign);
		});
	}
}
