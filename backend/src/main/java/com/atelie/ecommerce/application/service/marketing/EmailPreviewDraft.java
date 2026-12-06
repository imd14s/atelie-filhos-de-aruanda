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
 */
public record EmailPreviewDraft(
        AutomationType automationType,
        String subject,
        String content,
        UUID signatureId,
        String scenarioId
) {}
