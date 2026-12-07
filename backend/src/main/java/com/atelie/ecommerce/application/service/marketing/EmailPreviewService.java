package com.atelie.ecommerce.application.service.marketing;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.mail.MessagingException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;

/**
 * Admin e-mail preview with simulated data and test sends to the admin's own inbox.
 * Uses {@link EmailRenderPipeline}, the same path as the real delivery.
 */
@Service
public class EmailPreviewService {

    private static final Logger log = LoggerFactory.getLogger(EmailPreviewService.class);
    private static final Duration TEST_SEND_COOLDOWN = Duration.ofSeconds(30);
    private static final String TEST_SUBJECT_PREFIX = "[TESTE] ";

    private final EmailRenderPipeline renderPipeline;
    private final EmailSampleScenarioCatalog scenarioCatalog;
    private final EmailService emailService;
    private final Map<String, Instant> lastTestSendByUser = new ConcurrentHashMap<>();

    /**
     * @param renderPipeline  shared rendering path
     * @param scenarioCatalog simulated-data scenarios
     * @param emailService    SMTP delivery
     */
    public EmailPreviewService(final EmailRenderPipeline renderPipeline,
            final EmailSampleScenarioCatalog scenarioCatalog, final EmailService emailService) {
        this.renderPipeline = renderPipeline;
        this.scenarioCatalog = scenarioCatalog;
        this.emailService = emailService;
    }

    /**
     * Lists simulated-data scenarios for an automation type.
     *
     * @param type automation type (null = generic)
     * @return scenarios, "default" first
     */
    public List<EmailSampleScenarioCatalog.SampleScenario> listScenarios(final AutomationType type) {
        return scenarioCatalog.listScenarios(type);
    }

    /**
     * Renders the template being edited with the chosen scenario, exactly as it would be delivered.
     *
     * @param request        template being edited + scenario
     * @param requesterEmail authenticated user's e-mail (used in the unsubscribe link)
     * @return rendered e-mail
     */
    public RenderedEmail preview(final EmailPreviewDraft request, final String requesterEmail) {
        Map<String, Object> context = scenarioCatalog.buildContext(request.automationType(), request.scenarioId());
        String subject = request.subject() != null ? request.subject() : "";
        if (request.preheader() == null || request.preheader().isBlank()) {
            return renderPipeline.render(subject, request.content(), context, request.signatureId(), requesterEmail);
        }
        return renderPipeline.render(subject, request.content(), request.preheader(), context,
                request.signatureId(), requesterEmail);
    }

    /**
     * Sends the rendered preview to the authenticated user only, with "[TESTE]" in the subject.
     * Limited to one send every 30 seconds per user; a failed send does not consume the limit.
     *
     * @param request        template being edited + scenario
     * @param requesterEmail authenticated user's e-mail (the only possible recipient)
     * @return the e-mail that was sent
     * @throws BusinessException when the user has no e-mail, is within the cooldown or delivery fails
     */
    public RenderedEmail sendTest(final EmailPreviewDraft request, final String requesterEmail) {
        if (requesterEmail == null || requesterEmail.isBlank()) {
            throw new BusinessException("Seu usuário não possui e-mail cadastrado para receber o teste.");
        }
        Instant currentTime = Instant.now();
        Instant lastSend = lastTestSendByUser.get(requesterEmail);
        if (lastSend != null && Duration.between(lastSend, currentTime).compareTo(TEST_SEND_COOLDOWN) < 0) {
            throw new BusinessException("Aguarde 30 segundos entre um e-mail de teste e outro.");
        }

        RenderedEmail rendered = preview(request, requesterEmail);
        RenderedEmail testEmail = rendered.withSubject(TEST_SUBJECT_PREFIX + rendered.subject());
        try {
            emailService.deliver(requesterEmail, testEmail);
        } catch (MessagingException | RuntimeException exception) {
            log.error("Test e-mail to {} failed: {}", PiiMaskingUtil.maskEmail(requesterEmail), exception.getMessage());
            throw new BusinessException("Não foi possível enviar o e-mail de teste: " + exception.getMessage(),
                    exception);
        }
        lastTestSendByUser.put(requesterEmail, currentTime);
        return testEmail;
    }
}
