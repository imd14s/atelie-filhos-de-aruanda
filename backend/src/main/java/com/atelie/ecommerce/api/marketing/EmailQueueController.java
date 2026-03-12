package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.application.service.marketing.EmailQueueService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/marketing/email-queue")
@RequiredArgsConstructor
public class EmailQueueController {

    private final EmailQueueService emailQueueService;

    @GetMapping
    public List<EmailQueue> listAll() {
        return emailQueueService.listAll();
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<EmailQueue> retry(@PathVariable UUID id) {
        EmailQueue result = emailQueueService.retry(id);
        if (result != null) {
            return ResponseEntity.ok(result);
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

    @PostMapping("/retry-failed")
    public ResponseEntity<Void> retryAllFailed() {
        emailQueueService.retryAllFailed();
        return ResponseEntity.ok().build();
    }
}
