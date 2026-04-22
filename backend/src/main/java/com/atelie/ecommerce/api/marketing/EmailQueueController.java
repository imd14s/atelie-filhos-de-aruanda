package com.atelie.ecommerce.api.marketing;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.atelie.ecommerce.application.dto.marketing.EmailQueueResponse;
import com.atelie.ecommerce.application.service.marketing.EmailQueueService;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;

/**
 * Controller para gestão da fila de entity-mails de marketing.
 */
@RestController
@RequestMapping("/api/marketing/email-queue")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class EmailQueueController {
 
    private final EmailQueueService emailQueueService;
 
    @GetMapping
    public Page<EmailQueueResponse> listAll(@PageableDefault(size = 20) Pageable pageable) {
        return emailQueueService.listAll(pageable).map(EmailQueueResponse::fromDomain);
    }
 
    @PostMapping("/{entityId}/retries")
    public ResponseEntity<EmailQueueResponse> retry(@PathVariable UUID entityId) {
        EmailQueue result = emailQueueService.retry(entityId);
        if (result != null) {
            return ResponseEntity.ok(EmailQueueResponse.fromDomain(result));
        }
        return ResponseEntity.notFound().build();
    }
 
    @DeleteMapping("/{entityId}")
    public ResponseEntity<Void> delete(@PathVariable UUID entityId) {
        if (emailQueueService.delete(entityId)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
 
    @PostMapping("/retries")
    public ResponseEntity<Void> retryAllFailed() {
        emailQueueService.retryAllFailed();
        return ResponseEntity.ok().build();
    }
}
