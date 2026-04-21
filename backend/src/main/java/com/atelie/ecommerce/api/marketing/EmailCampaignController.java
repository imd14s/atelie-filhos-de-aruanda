package com.atelie.ecommerce.api.marketing;

import java.util.UUID;

import com.atelie.ecommerce.application.dto.marketing.CampaignStatusUpdateRequest;
import com.atelie.ecommerce.application.dto.marketing.EmailCampaignRequest;
import com.atelie.ecommerce.application.dto.marketing.EmailCampaignResponse;
import com.atelie.ecommerce.application.service.marketing.EmailCampaignService;
import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;






/**
 * Controller para gerenciamento de campanhas de e-mail marketing.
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

    @GetMapping("/{id}")
    public EmailCampaignResponse getStatus(@PathVariable UUID id) {
        return EmailCampaignResponse.fromDomain(campaignService.getCampaignStatus(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> updateStatus(@PathVariable UUID id, @Valid @RequestBody CampaignStatusUpdateRequest request) {
        String action = request.action();
        if ("START".equalsIgnoreCase(action)) {
            campaignService.startCampaign(id);
        } else if ("CANCEL".equalsIgnoreCase(action)) {
            campaignService.cancelCampaign(id);
        } else {
            // Outras ações poderiam ser implementadas no service (PAUSE, RESUME)
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public EmailCampaignResponse updateCampaign(@PathVariable UUID id, @Valid @RequestBody EmailCampaignRequest request) {
        EmailCampaign campaign = campaignService.updateCampaign(id, request.toDomain(id));
        return EmailCampaignResponse.fromDomain(campaign);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCampaign(@PathVariable UUID id) {
        campaignService.deleteCampaign(id);
        return ResponseEntity.noContent().build();
    }
}
