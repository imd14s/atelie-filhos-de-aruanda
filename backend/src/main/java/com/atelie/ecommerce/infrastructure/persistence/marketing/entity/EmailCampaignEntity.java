package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;

@Entity
@Table(name = "email_campaigns")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailCampaignEntity {

@Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID entityId;

	@Column(name = "name", nullable = false)
	private String name;

	@Column(nullable = false)
	private String subject;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String content;

	@Column(name = "preheader", length = 200)
	private String preheader;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private EmailCampaign.CampaignStatus status;

	@Column(name = "total_recipients")
	private Integer totalRecipients;

	@Column(name = "sent_count")
	private Integer sentCount;

	@Column(name = "audience")
	private String audience;

	@Column(name = "signature_id")
	private UUID signatureId;

	@Column(name = "scheduled_at")
	private LocalDateTime scheduledAt;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@PrePersist
	protected void onCreate() {
		createdAt = LocalDateTime.now();
		updatedAt = LocalDateTime.now();
		if (status == null)
			status = EmailCampaign.CampaignStatus.PENDING;
		if (sentCount == null)
			sentCount = 0;
		if (totalRecipients == null)
			totalRecipients = 0;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

    public UUID getEntityId() { return entityId; }
    public void setEntityId(UUID entityId) { this.entityId = entityId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public EmailCampaign.CampaignStatus getStatus() { return status; }
    public void setStatus(EmailCampaign.CampaignStatus status) { this.status = status; }
    public Integer getTotalRecipients() { return totalRecipients; }
    public void setTotalRecipients(Integer totalRecipients) { this.totalRecipients = totalRecipients; }
    public Integer getSentCount() { return sentCount; }
    public void setSentCount(Integer sentCount) { this.sentCount = sentCount; }
    public String getAudience() { return audience; }
    public void setAudience(String audience) { this.audience = audience; }
    public UUID getSignatureId() { return signatureId; }
    public void setSignatureId(UUID signatureId) { this.signatureId = signatureId; }
    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
