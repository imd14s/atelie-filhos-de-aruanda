package com.atelie.ecommerce.application.service.marketing;

import java.util.List;

/**
 * Final e-mail exactly as it is delivered: subject, full HTML document and metadata
 * used by the admin preview.
 *
 * @param subject              final subject (placeholders already substituted)
 * @param html                 full HTML document (brand layout, signature, footer)
 * @param preheader            inbox preview text extracted from the body
 * @param unsubscribeLink      unsubscribe URL embedded in the footer and List-Unsubscribe header
 * @param unfilledPlaceholders placeholder names still present after substitution, in order of appearance
 * @param sizeBytes            UTF-8 size of the HTML (Gmail clips messages above ~102KB)
 */
public record RenderedEmail(
        String subject,
        String html,
        String preheader,
        String unsubscribeLink,
        List<String> unfilledPlaceholders,
        int sizeBytes) {

    /**
     * Returns a copy with a different subject (e.g. "[TESTE]" prefix for test sends).
     *
     * @param newSubject subject to use
     * @return new RenderedEmail with the given subject
     */
    public RenderedEmail withSubject(final String newSubject) {
        return new RenderedEmail(newSubject, html, preheader, unsubscribeLink, unfilledPlaceholders, sizeBytes);
    }
}
