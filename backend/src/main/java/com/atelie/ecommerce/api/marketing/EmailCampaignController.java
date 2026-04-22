package com.atelie.ecommerce.api.marketing;

import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.atelie.ecommerce.application.dto.marketing.CampaignStatusUpdateRequest;
import com.atelie.ecommerce.application.dto.marketing.EmailCampaignRequest;
import com.atelie.ecommerce.application.dto.marketing.EmailCampaignResponse;
import com.atelie.ecommerce.application.service.marketing.EmailCampaignService;
import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;

/**
 * Controller para gerenciamento de campanhas de entity-mail marketing.
 */
@RestController
@RequestMapping("/api/marketing/campaigns")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('EMPLOYEE')")
public class EmailCampaignController {

    private final EmailCampaignService campaignService;

    @PostMapping
    public ResponseEntity<EmailCampaignResponse> createCampaign(@Valid @RequestBody EmailCampaignRequest request) {
        EmailCampaign campaign = campaignService.createCampaign(request.toDomain(null));
        return ResponseEntity.status(HttpStatus.CREATED).body(EmailCampaignResponse.fromDomain(campaign));
    }

    @GetMapping
    public Page<EmailCampaignResponse> listAll(@PageableDefault(size = 20) Pageable pageable) {
        return campaignService.listAll(pageable).map(EmailCampaignResponse::fromDomain);
    }

    @GetMapping("/{entityId}")
    public EmailCampaignResponse getStatus(@PathVariable UUID entityId) {
        return EmailCampaignResponse.fromDomain(campaignService.getCampaignStatus(entityId));
    }

    @PatchMapping("/{entityId}/status")
    public ResponseEntity<Void> updateStatus(@PathVariable UUID entityId, @Valid @RequestBody CampaignStatusUpdateRequest request) {
        String action = request.action();
        if ("START".equalsIgnoreCase(action)) {
            campaignService.startCampaign(entityId);
        } else if ("CANCEL".equalsIgnoreCase(action)) {
            campaignService.cancelCampaign(entityId);
        } else {
            // Outras ações poderiam ser implementadas no service (PAUSE, RESUME)
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{entityId}")
    public EmailCampaignResponse updateCampaign(@PathVariable UUID entityId, @Valid @RequestBody EmailCampaignRequest request) {
        EmailCampaign campaign = campaignService.updateCampaign(entityId, request.toDomain(entityId));
        return EmailCampaignResponse.fromDomain(campaign);
    }

    @DeleteMapping("/{entityId}")
    public ResponseEntity<Void> deleteCampaign(@PathVariable UUID entityId) {
        campaignService.deleteCampaign(entityId);
        return ResponseEntity.noContent().build();
    }
}
