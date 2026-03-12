package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/marketing/email-queue")
public class EmailQueueController {

    private final JpaEmailQueueRepository repository;

    public EmailQueueController(JpaEmailQueueRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<EmailQueue> listAll() {
        return repository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "scheduledAt"));
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<EmailQueue> retry(@PathVariable UUID id) {
        return repository.findById(id).map(email -> {
            email.setStatus(EmailQueue.EmailStatus.PENDING);
            email.setRetryCount(0);
            email.setLastError(null);
            email.setScheduledAt(LocalDateTime.now());
            return ResponseEntity.ok(repository.save(email));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/retry-failed")
    public ResponseEntity<Void> retryAllFailed() {
        List<EmailQueue> failed = repository.findByStatus(EmailQueue.EmailStatus.FAILED);

        failed.forEach(email -> {
            email.setStatus(EmailQueue.EmailStatus.PENDING);
            email.setRetryCount(0);
            email.setLastError(null);
            email.setScheduledAt(LocalDateTime.now());
        });

        repository.saveAll(failed);
        return ResponseEntity.ok().build();
    }
}
