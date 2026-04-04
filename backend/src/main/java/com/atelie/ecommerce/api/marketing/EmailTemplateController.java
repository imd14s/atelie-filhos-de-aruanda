package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.EmailTemplateRequest;
import com.atelie.ecommerce.api.marketing.dto.EmailTemplateResponse;
import com.atelie.ecommerce.application.service.marketing.EmailTemplateService;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Controller para gerenciamento de templates de e-mail de marketing e automação.
 */
@RestController
@RequestMapping("/api/marketing/email-templates")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
public class EmailTemplateController {

    private final EmailTemplateService templateService;

    @GetMapping
    public List<EmailTemplateResponse> listAll() {
        return templateService.getAllTemplates().stream()
                .map(EmailTemplateResponse::fromDomain)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public EmailTemplateResponse getById(@PathVariable UUID id) {
        return EmailTemplateResponse.fromDomain(templateService.getTemplateById(id));
    }

    @PostMapping
    public ResponseEntity<EmailTemplateResponse> create(@Valid @RequestBody EmailTemplateRequest request) {
        EmailTemplate template = templateService.saveTemplate(request.toDomain(null));
        return ResponseEntity.status(HttpStatus.CREATED).body(EmailTemplateResponse.fromDomain(template));
    }

    @PutMapping("/{id}")
    public EmailTemplateResponse update(@PathVariable UUID id, @Valid @RequestBody EmailTemplateRequest request) {
        EmailTemplate template = templateService.saveTemplate(request.toDomain(id));
        return EmailTemplateResponse.fromDomain(template);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        templateService.deleteTemplate(id);
        return ResponseEntity.noContent().build();
    }
}
