package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;

@Entity
@Table(name = "email_queue")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailQueueEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String recipient;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmailQueue.EmailPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmailQueue.EmailStatus status;

    @Column(name = "type")
    private String type;

    @Column(name = "scheduled_at")
    private LocalDateTime scheduledAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "last_attempt_at")
    private LocalDateTime lastAttemptAt;

    @Column(name = "retry_count")
    private Integer retryCount;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "campaign_id")
    private UUID campaignId;

    @Column(name = "signature_id")
    private UUID signatureId;

    @PrePersist
    protected void onCreate() {
        if (priority == null)
            priority = EmailQueue.EmailPriority.LOW;
        if (status == null)
            status = EmailQueue.EmailStatus.PENDING;
        if (retryCount == null)
            retryCount = 0;
        if (scheduledAt == null)
            scheduledAt = LocalDateTime.now();
    }
}
