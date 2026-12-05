package com.atelie.ecommerce.application.dto.marketing;

import java.util.List;

import com.atelie.ecommerce.application.service.marketing.RenderedEmail;

/**
 * Faithful e-mail preview returned to the dashboard.
 *
 * @param subject              final subject
 * @param html                 full HTML document, identical to the delivered e-mail
 * @param preheader            inbox preview text
 * @param unfilledPlaceholders placeholders without a value
 * @param sizeBytes            HTML size in bytes (Gmail clips above ~102KB)
 */
public record EmailPreviewResponse(
        String subject,
        String html,
        String preheader,
        List<String> unfilledPlaceholders,
        int sizeBytes
) {

    /**
     * Maps a rendered e-mail to the API response.
     *
     * @param rendered rendered e-mail
     * @return response DTO
     */
    public static EmailPreviewResponse fromRendered(final RenderedEmail rendered) {
        return new EmailPreviewResponse(rendered.subject(), rendered.html(), rendered.preheader(),
                rendered.unfilledPlaceholders(), rendered.sizeBytes());
    }
}
