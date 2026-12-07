package com.atelie.ecommerce.application.dto.marketing;

import com.atelie.ecommerce.application.service.marketing.EmailSampleScenarioCatalog;

/**
 * Simulated-data scenario option for the preview selector.
 *
 * @param id    scenario id
 * @param label human-readable label
 */
public record EmailPreviewScenarioResponse(String id, String label) {

    /**
     * Maps a catalog scenario to the API response.
     *
     * @param scenario catalog scenario
     * @return response DTO
     */
    public static EmailPreviewScenarioResponse fromScenario(final EmailSampleScenarioCatalog.SampleScenario scenario) {
        return new EmailPreviewScenarioResponse(scenario.id(), scenario.label());
    }
}
