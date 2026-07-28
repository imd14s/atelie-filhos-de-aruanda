package com.atelie.ecommerce.api.marketing;

import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.marketing.EmailTemplateRequest;
import com.atelie.ecommerce.application.dto.marketing.EmailTemplateRequest.Create;
import com.atelie.ecommerce.application.dto.marketing.EmailTemplateRequest.Update;
import com.atelie.ecommerce.application.dto.marketing.EmailTemplateResponse;
import com.atelie.ecommerce.application.dto.marketing.PreviewDraftRequest;
import com.atelie.ecommerce.application.service.marketing.EmailTemplateService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

/** Controller para gerenciamento de templates de e-mail de marketing e automacao. */
@RestController
@RequestMapping("/api/marketing/email-templates")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('EMPLOYEE')")
public class EmailTemplateController {

    private final EmailTemplateService templateService;

    @GetMapping
    public Page<EmailTemplateResponse> listAll(@PageableDefault(size = 100) Pageable pageable) {
        return templateService.getAllTemplates(pageable).map(EmailTemplateResponse::fromDomain);
    }

    @GetMapping("/{id}")
    public EmailTemplateResponse getById(@PathVariable UUID id) {
        return EmailTemplateResponse.fromDomain(templateService.getTemplateById(id));
    }

    @GetMapping(value = "/{id}/preview", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> previewTemplate(
            @PathVariable UUID id,
            @RequestParam(required = false) Map<String, String> allParams) {
        String html = templateService.renderPreview(id, allParams);
        return ResponseEntity.ok(html);
    }

    @GetMapping(value = "/default-html/{type}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> getDefaultHtml(@PathVariable AutomationType type) {
        String html = templateService.getDefaultContentForType(type);
        return ResponseEntity.ok(html);
    }

    @PostMapping(value = "/preview-draft", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> previewDraft(@Validated @RequestBody PreviewDraftRequest request) {
        String html = templateService.renderDraft(request.automationType(), request.content(), request.signatureId());
        return ResponseEntity.ok(html);
    }

    @PostMapping
    public ResponseEntity<EmailTemplateResponse> create(
            @Validated(Create.class) @RequestBody EmailTemplateRequest request) {
        EmailTemplate template = templateService.saveTemplate(request.toDomain(null));
        return ResponseEntity.status(HttpStatus.CREATED).body(EmailTemplateResponse.fromDomain(template));
    }

    @PutMapping("/{id}")
    public EmailTemplateResponse update(@PathVariable UUID id,
            @Validated(Update.class) @RequestBody EmailTemplateRequest request) {
        EmailTemplate template = templateService.updateTemplate(id, request.toDomain(id));
        return EmailTemplateResponse.fromDomain(template);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        templateService.deleteTemplate(id);
        return ResponseEntity.noContent().build();
    }
}
