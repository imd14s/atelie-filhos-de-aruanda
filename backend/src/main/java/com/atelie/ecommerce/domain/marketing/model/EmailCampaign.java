package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class EmailCampaign {

    private UUID id;
    private String name;
    private String subject;
    private String content;
    /** Inbox preview text written by the admin (blank = extracted from the body). */
    private String preheader;
    private CampaignStatus status;
    private Integer totalRecipients;
    private Integer sentCount;
    private String audience;
    private UUID signatureId;
    private LocalDateTime scheduledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EmailCampaign() {}

    public EmailCampaign(UUID id, String name, String subject, String content,
            CampaignStatus status, Integer totalRecipients, Integer sentCount,
            String audience, UUID signatureId, LocalDateTime scheduledAt,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.subject = subject;
        this.content = content;
        this.status = status;
        this.totalRecipients = totalRecipients;
        this.sentCount = sentCount;
        this.audience = audience;
        this.signatureId = signatureId;
        this.scheduledAt = scheduledAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTitle() { return name; }
    public void setTitle(String title) { this.name = title; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getPreheader() { return preheader; }
    public void setPreheader(String preheader) { this.preheader = preheader; }
    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }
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

    public enum CampaignStatus {
        PENDING, SENDING, PAUSED, COMPLETED, FAILED
    }

    public static EmailCampaignBuilder builder() { return new EmailCampaignBuilder(); }

    public static class EmailCampaignBuilder {
        private UUID id;
        private String name;
        private String subject;
        private String content;
        private String preheader;
        private CampaignStatus status;
        private Integer totalRecipients;
        private Integer sentCount;
        private String audience;
        private UUID signatureId;
        private LocalDateTime scheduledAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public EmailCampaignBuilder id(UUID id) { this.id = id; return this; }
        public EmailCampaignBuilder name(String name) { this.name = name; return this; }
        public EmailCampaignBuilder title(String title) { this.name = title; return this; }
        public EmailCampaignBuilder subject(String subject) { this.subject = subject; return this; }
        public EmailCampaignBuilder content(String content) { this.content = content; return this; }
        public EmailCampaignBuilder preheader(String preheader) { this.preheader = preheader; return this; }
        public EmailCampaignBuilder status(CampaignStatus status) { this.status = status; return this; }
        public EmailCampaignBuilder totalRecipients(Integer totalRecipients) { this.totalRecipients = totalRecipients; return this; }
        public EmailCampaignBuilder sentCount(Integer sentCount) { this.sentCount = sentCount; return this; }
        public EmailCampaignBuilder audience(String audience) { this.audience = audience; return this; }
        public EmailCampaignBuilder signatureId(UUID signatureId) { this.signatureId = signatureId; return this; }
        public EmailCampaignBuilder scheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; return this; }
        public EmailCampaignBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public EmailCampaignBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public EmailCampaign build() {
            EmailCampaign campaign = new EmailCampaign(id, name, subject, content, status,
                    totalRecipients, sentCount, audience, signatureId,
                    scheduledAt, createdAt, updatedAt);
            campaign.setPreheader(preheader);
            return campaign;
        }
    }
	@Override
	public boolean equals(Object other) {
		if (this == other) return true;
		if (other == null || getClass() != other.getClass()) return false;
		EmailCampaign that = (EmailCampaign) other;
		return java.util.Objects.equals(id, that.id) &&
				java.util.Objects.equals(name, that.name) &&
				java.util.Objects.equals(subject, that.subject) &&
				java.util.Objects.equals(content, that.content) &&
				java.util.Objects.equals(preheader, that.preheader) &&
				status == that.status &&
				java.util.Objects.equals(totalRecipients, that.totalRecipients) &&
				java.util.Objects.equals(sentCount, that.sentCount) &&
				java.util.Objects.equals(audience, that.audience) &&
				java.util.Objects.equals(signatureId, that.signatureId) &&
				java.util.Objects.equals(scheduledAt, that.scheduledAt);
	}

	@Override
	public int hashCode() {
		return java.util.Objects.hash(id, name, subject, content, preheader, status, totalRecipients, sentCount, audience, signatureId, scheduledAt);
	}

	@Override
	public String toString() {
		return "EmailCampaign{" +
				"id=" + id +
				", name='" + name + '\'' +
				", subject='" + subject + '\'' +
				", content='" + content + '\'' +
				", status=" + status +
				", totalRecipients=" + totalRecipients +
				", sentCount=" + sentCount +
				", audience='" + audience + '\'' +
				", signatureId=" + signatureId +
				", scheduledAt=" + scheduledAt +
				", createdAt=" + createdAt +
				", updatedAt=" + updatedAt +
				'}';
	}
}
