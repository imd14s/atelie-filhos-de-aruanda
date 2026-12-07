package com.atelie.ecommerce.api.marketing;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.marketing.EmailPreviewRequest;
import com.atelie.ecommerce.application.dto.marketing.EmailPreviewResponse;
import com.atelie.ecommerce.application.dto.marketing.EmailPreviewScenarioResponse;
import com.atelie.ecommerce.application.dto.marketing.EmailTestSendResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.EmailPreviewDraft;
import com.atelie.ecommerce.application.service.marketing.EmailPreviewService;
import com.atelie.ecommerce.application.service.marketing.RenderedEmail;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;

/**
 * Faithful e-mail preview for the admin editor: simulated-data scenarios, rendering of the
 * template being edited (same path as the real delivery) and test sends to the admin's own inbox.
 */
@RestController
@RequestMapping("/api/marketing/email-preview")
@PreAuthorize("hasRole('ADMIN') or hasRole('EMPLOYEE')")
public class EmailPreviewController {

    private final EmailPreviewService previewService;

    /**
     * @param previewService preview and test-send service
     */
    public EmailPreviewController(final EmailPreviewService previewService) {
        this.previewService = previewService;
    }

    /**
     * Lists simulated-data scenarios for an automation type.
     *
     * @param type automation type
     * @return scenario options
     */
    @GetMapping("/scenarios/{type}")
    public List<EmailPreviewScenarioResponse> listScenarios(@PathVariable final AutomationType type) {
        return previewService.listScenarios(type).stream()
                .map(EmailPreviewScenarioResponse::fromScenario)
                .toList();
    }

    /**
     * Renders the template being edited with simulated data, exactly as it would be delivered.
     *
     * @param request   template being edited + scenario
     * @param principal authenticated user
     * @return subject, full HTML, preheader, unfilled placeholders and size
     */
    @PostMapping("/render")
    public EmailPreviewResponse render(@Validated @RequestBody final EmailPreviewRequest request,
            @AuthenticationPrincipal final UserPrincipal principal) {
        return EmailPreviewResponse.fromRendered(previewService.preview(toDraft(request), principal.getEmail()));
    }

    /**
     * Sends the rendered preview to the authenticated user's own e-mail (never to another address).
     *
     * @param request   template being edited + scenario
     * @param principal authenticated user (the only recipient)
     * @return recipient and subject sent
     */
    @PostMapping("/send-test")
    public EmailTestSendResponse sendTest(@Validated @RequestBody final EmailPreviewRequest request,
            @AuthenticationPrincipal final UserPrincipal principal) {
        RenderedEmail sent = previewService.sendTest(toDraft(request), principal.getEmail());
        return new EmailTestSendResponse(principal.getEmail(), sent.subject());
    }

    /**
     * Converts the validated HTTP request into the service-side draft.
     *
     * @param request validated request body
     * @return draft consumed by the preview service
     */
    private EmailPreviewDraft toDraft(final EmailPreviewRequest request) {
        return new EmailPreviewDraft(request.automationType(), request.subject(), request.content(),
                request.signatureId(), request.scenarioId(), request.preheader());
    }
}
