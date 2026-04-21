package com.atelie.ecommerce.api.marketing;

import java.util.UUID;

import com.atelie.ecommerce.application.dto.marketing.EmailQueueResponse;
import com.atelie.ecommerce.application.service.marketing.EmailQueueService;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


 
 

 
/**
 * Controller para gestão da fila de e-mails de marketing.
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
 
    @PostMapping("/{id}/retries")
    public ResponseEntity<EmailQueueResponse> retry(@PathVariable UUID id) {
        EmailQueue result = emailQueueService.retry(id);
        if (result != null) {
            return ResponseEntity.ok(EmailQueueResponse.fromDomain(result));
        }
        return ResponseEntity.notFound().build();
    }
 
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (emailQueueService.delete(id)) {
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
