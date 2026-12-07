package com.atelie.ecommerce.application.service.marketing;

import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;

/**
 * Template being edited by the admin, as seen by the preview service. Decouples
 * {@link EmailPreviewService} from the HTTP request format (validated in the controller).
 *
 * @param automationType automation type (null = generic e-mail, e.g. campaign)
 * @param subject        subject with placeholders (optional)
 * @param content        body HTML with placeholders
 * @param signatureId    optional signature id
 * @param scenarioId     simulated-data scenario id (null = "default")
 * @param preheader      inbox preview text with placeholders (blank = extracted from the body)
 */
public record EmailPreviewDraft(
        AutomationType automationType,
        String subject,
        String content,
        UUID signatureId,
        String scenarioId,
        String preheader
) {

    /**
     * Draft without inbox preview text (the text is extracted from the body).
     *
     * @param automationType automation type (null = generic e-mail)
     * @param subject        subject with placeholders
     * @param content        body HTML with placeholders
     * @param signatureId    optional signature id
     * @param scenarioId     simulated-data scenario id
     */
    public EmailPreviewDraft(final AutomationType automationType, final String subject, final String content,
            final UUID signatureId, final String scenarioId) {
        this(automationType, subject, content, signatureId, scenarioId, null);
    }
}
