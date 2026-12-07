package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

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
    @Column(name = "id")
    private UUID id;

	@Column(nullable = false)
	private String recipient;

	@Column(nullable = false)
	private String subject;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String content;

	@Column(name = "preheader", length = 200)
	private String preheader;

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

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public EmailQueue.EmailPriority getPriority() {
        return priority;
    }

    public void setPriority(EmailQueue.EmailPriority priority) {
        this.priority = priority;
    }

    public EmailQueue.EmailStatus getStatus() {
        return status;
    }

    public void setStatus(EmailQueue.EmailStatus status) {
        this.status = status;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }

    public LocalDateTime getLastAttemptAt() {
        return lastAttemptAt;
    }

    public void setLastAttemptAt(LocalDateTime lastAttemptAt) {
        this.lastAttemptAt = lastAttemptAt;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public UUID getCampaignId() {
        return campaignId;
    }

    public void setCampaignId(UUID campaignId) {
        this.campaignId = campaignId;
    }

    public UUID getSignatureId() {
        return signatureId;
    }

    public void setSignatureId(UUID signatureId) {
        this.signatureId = signatureId;
    }
}
