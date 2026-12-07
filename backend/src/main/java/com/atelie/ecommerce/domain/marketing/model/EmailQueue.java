package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class EmailQueue {
	private UUID id;


	private String recipient;
	private String subject;
	private String content;
	/** Inbox preview text with placeholders already substituted (blank = extracted from the body). */
	private String preheader;
	private EmailPriority priority;
	private EmailStatus status;
	private String type;
	private LocalDateTime scheduledAt;
	private LocalDateTime sentAt;
	private LocalDateTime lastAttemptAt;
	private Integer retryCount;
	private String lastError;
	private UUID campaignId;
	private UUID signatureId;
	public EmailQueue() {}

	public EmailQueue(UUID id, String recipient, String subject, String content, EmailPriority priority,
			EmailStatus status, String type, LocalDateTime scheduledAt, LocalDateTime sentAt,
			LocalDateTime lastAttemptAt, Integer retryCount, String lastError, UUID campaignId, UUID signatureId) {
		this.id = id;
		this.recipient = recipient;
		this.subject = subject;
		this.content = content;
		this.priority = priority;
		this.status = status;
		this.type = type;
		this.scheduledAt = scheduledAt;
		this.sentAt = sentAt;
		this.lastAttemptAt = lastAttemptAt;
		this.retryCount = retryCount;
		this.lastError = lastError;
		this.campaignId = campaignId;
		this.signatureId = signatureId;
	}

	public static class EmailQueueBuilder {
		private UUID id;
		private String recipient;
		private String subject;
		private String content;
		private String preheader;
		private EmailPriority priority;
		private EmailStatus status;
		private String type;
		private LocalDateTime scheduledAt;
		private LocalDateTime sentAt;
		private LocalDateTime lastAttemptAt;
		private Integer retryCount;
		private String lastError;
		private UUID campaignId;
		private UUID signatureId;

		public EmailQueueBuilder id(UUID id) { this.id = id; return this; }
		public EmailQueueBuilder recipient(String recipient) { this.recipient = recipient; return this; }
		public EmailQueueBuilder subject(String subject) { this.subject = subject; return this; }
		public EmailQueueBuilder content(String content) { this.content = content; return this; }
		public EmailQueueBuilder preheader(String preheader) { this.preheader = preheader; return this; }
		public EmailQueueBuilder priority(EmailPriority priority) { this.priority = priority; return this; }
		public EmailQueueBuilder status(EmailStatus status) { this.status = status; return this; }
		public EmailQueueBuilder type(String type) { this.type = type; return this; }
		public EmailQueueBuilder scheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; return this; }
		public EmailQueueBuilder sentAt(LocalDateTime sentAt) { this.sentAt = sentAt; return this; }
		public EmailQueueBuilder lastAttemptAt(LocalDateTime lastAttemptAt) { this.lastAttemptAt = lastAttemptAt; return this; }
		public EmailQueueBuilder retryCount(Integer retryCount) { this.retryCount = retryCount; return this; }
		public EmailQueueBuilder lastError(String lastError) { this.lastError = lastError; return this; }
		public EmailQueueBuilder campaignId(UUID campaignId) { this.campaignId = campaignId; return this; }
		public EmailQueueBuilder signatureId(UUID signatureId) { this.signatureId = signatureId; return this; }

		public EmailQueue build() {
			EmailQueue email = new EmailQueue(id, recipient, subject, content, priority, status, type, scheduledAt,
					sentAt, lastAttemptAt, retryCount, lastError, campaignId, signatureId);
			email.setPreheader(preheader);
			return email;
		}
	}

	public UUID getId() { return id; }
	public void setId(UUID id) { this.id = id; }
	public String getRecipient() { return recipient; }
	public void setRecipient(String recipient) { this.recipient = recipient; }
	public String getSubject() { return subject; }
	public void setSubject(String subject) { this.subject = subject; }
	public String getContent() { return content; }
	public void setContent(String content) { this.content = content; }
	public String getPreheader() { return preheader; }
	public void setPreheader(String preheader) { this.preheader = preheader; }
	public EmailPriority getPriority() { return priority; }
	public void setPriority(EmailPriority priority) { this.priority = priority; }
	public EmailStatus getStatus() { return status; }
	public void setStatus(EmailStatus status) { this.status = status; }
	public String getType() { return type; }
	public void setType(String type) { this.type = type; }
	public LocalDateTime getScheduledAt() { return scheduledAt; }
	public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }
	public LocalDateTime getSentAt() { return sentAt; }
	public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
	public LocalDateTime getLastAttemptAt() { return lastAttemptAt; }
	public void setLastAttemptAt(LocalDateTime lastAttemptAt) { this.lastAttemptAt = lastAttemptAt; }
	public Integer getRetryCount() { return retryCount; }
	public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }
	public String getLastError() { return lastError; }
	public void setLastError(String lastError) { this.lastError = lastError; }
	public UUID getCampaignId() { return campaignId; }
	public void setCampaignId(UUID campaignId) { this.campaignId = campaignId; }
	public UUID getSignatureId() { return signatureId; }
	public void setSignatureId(UUID signatureId) { this.signatureId = signatureId; }

	public enum EmailPriority {
		LOW, MEDIUM, HIGH
	}

	public enum EmailStatus {
		PENDING, PROCESSING, SENT, FAILED, CANCELLED
	}

	public static EmailQueueBuilder builder() {
		return new EmailQueueBuilder();
	}
}
