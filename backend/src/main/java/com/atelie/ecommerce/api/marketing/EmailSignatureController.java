package com.atelie.ecommerce.api.marketing;

import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.marketing.EmailSignatureRequest;
import com.atelie.ecommerce.application.dto.marketing.EmailSignatureResponse;
import com.atelie.ecommerce.application.service.marketing.EmailSignatureService;
import com.atelie.ecommerce.domain.marketing.model.EmailSignature;






/**
 * Controller para gerenciamento de assinaturas de e-mail de marketing.
 */
@RestController
@RequestMapping("/api/marketing/signatures")
@PreAuthorize("hasRole('ADMIN') or hasRole('EMPLOYEE')")
public class EmailSignatureController {

    private final EmailSignatureService service;

    public EmailSignatureController(EmailSignatureService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EmailSignatureResponse> save(@Valid @RequestBody EmailSignatureRequest request) {
        EmailSignature signature = service.save(request.toDomain(null));
        return ResponseEntity.status(HttpStatus.CREATED).body(EmailSignatureResponse.fromDomain(signature));
    }

    @GetMapping
    public Page<EmailSignatureResponse> listAll(@PageableDefault(size = 20) Pageable pageable) {
        return service.findAll(pageable).map(EmailSignatureResponse::fromDomain);
    }

    @GetMapping("/{id}")
    public EmailSignatureResponse findById(@PathVariable UUID id) {
        return EmailSignatureResponse.fromDomain(service.findById(id));
    }

    @PutMapping("/{id}")
    public EmailSignatureResponse update(@PathVariable UUID id, @Valid @RequestBody EmailSignatureRequest request) {
        EmailSignature signature = service.save(request.toDomain(id));
        return EmailSignatureResponse.fromDomain(signature);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<String> preview(@PathVariable UUID id) {
        EmailSignature sig = service.findById(id);
        return ResponseEntity.ok(service.generateHtml(sig));
    }
}
