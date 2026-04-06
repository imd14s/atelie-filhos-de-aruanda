package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.auth.gateway.UserGateway;
import com.atelie.ecommerce.domain.marketing.gateway.EmailCampaignGateway;
import com.atelie.ecommerce.domain.marketing.gateway.NewsletterGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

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

    @Transactional
    public EmailCampaign createCampaign(EmailCampaign campaign) {
        campaign.setStatus(EmailCampaign.CampaignStatus.PENDING);
        return campaignGateway.save(campaign);
    }

    @Transactional
    public EmailCampaign updateCampaign(UUID id, EmailCampaign dto) {
        EmailCampaign existing = campaignGateway.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Campanha não encontrada"));
        
        if (existing.getStatus() == EmailCampaign.CampaignStatus.SENDING
                || existing.getStatus() == EmailCampaign.CampaignStatus.COMPLETED) {
            throw new IllegalStateException("Não é possível editar uma campanha em envio ou concluída.");
        }
        
        existing.setName(dto.getName());
        existing.setSubject(dto.getSubject());
        existing.setAudience(dto.getAudience());
        existing.setContent(dto.getContent());
        existing.setSignatureId(dto.getSignatureId());
        
        return campaignGateway.save(existing);
    }

    @Transactional
    public void deleteCampaign(UUID id) {
        if (!campaignGateway.existsById(id)) {
            throw new IllegalArgumentException("Campanha não encontrada");
        }

        // Remove pending emails from queue to prevent sending deleted campaign emails
        List<EmailQueue> pendingEmails = emailQueueService.findByCampaignIdAndStatus(id,
                EmailQueue.EmailStatus.PENDING);
        emailQueueService.deleteAll(pendingEmails);

        campaignGateway.deleteById(id);
    }

    @Transactional
    public void cancelCampaign(UUID id) {
        EmailCampaign existing = campaignGateway.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Campanha não encontrada"));

        if (existing.getStatus() != EmailCampaign.CampaignStatus.SENDING) {
            throw new IllegalStateException("Apenas campanhas em envio podem ser canceladas.");
        }

        List<EmailQueue> pendingEmails = emailQueueService.findByCampaignIdAndStatus(id,
                EmailQueue.EmailStatus.PENDING);
        for (EmailQueue q : pendingEmails) {
            q.setStatus(EmailQueue.EmailStatus.FAILED);
            emailQueueService.save(q);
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
                EmailSignature sig = signatureService.findById(campaign.getSignatureId());
                signatureHtml = signatureService.generateHtml(sig);
            } catch (Exception e) {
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

            String customContent = finalContent;
            if (!"no-token".equals(recipient.token())) {
                String unsubscribeUrl = frontendUrl + "/unsubscribe?token=" + recipient.token();
                customContent += "<br><hr style=\"border:none;border-top:1px solid #eaeaea;margin:20px 0;\" />"
                        + "<p style=\"font-size:11px;color:#888;text-align:center;font-family:sans-serif;\">"
                        + "Não quer mais receber estes e-mails? "
                        + "<a href=\"" + unsubscribeUrl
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
                    .filter(sub -> Boolean.TRUE.equals(sub.getEmailVerified()))
                    .map(sub -> new RecipientInfo(sub.getEmail(), sub.getVerificationToken()))
                    .collect(Collectors.toList());
        } else if ("ALL_CUSTOMERS".equals(audience)) {
            return userGateway.findAll().stream()
                    .filter(u -> "CUSTOMER".equals(u.getRole().name()) && Boolean.TRUE.equals(u.getEmailVerified()))
                    .map(u -> new RecipientInfo(u.getEmail(), "no-token"))
                    .collect(Collectors.toList());
        } else if (audience.startsWith("PRODUCT:")) {
            try {
                UUID productId = UUID.fromString(audience.substring(8));
                return productFavoriteRepository.findByProductId(productId).stream()
                        .map(fav -> new RecipientInfo(fav.getUser().getEmail(), "no-token"))
                        .collect(Collectors.toList());
            } catch (Exception e) {
                return List.of();
            }
        }
        return List.of();
    }

    @Transactional
    public void sendManualMessage(String subject, String content, String audience) {
        EmailCampaign systemCampaign = new EmailCampaign();
        systemCampaign.setName("AUTO: " + subject);
        systemCampaign.setSubject(subject);
        systemCampaign.setContent(content);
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
