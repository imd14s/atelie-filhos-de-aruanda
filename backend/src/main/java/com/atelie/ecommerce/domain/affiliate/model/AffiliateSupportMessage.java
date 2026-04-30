package com.atelie.ecommerce.domain.affiliate.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * AffiliateSupportMessage entity representing a support message from a
 * Affiliate.
 *
 * <p>
 * Affiliates can send messages to the support team for assistance with their
 * account, commissions, or other program-related questions.
 *
 * <p>
 * Business Rules:
 *
 * <ul>
 * <li>Messages must have content (cannot be empty)
 * <li>Messages start with PENDING status
 * <li>Once answered, status changes to ANSWERED
 * <li>Messages can be closed after resolution
 * </ul>
 *
 * @param id
 *            Unique identifier for the message
 * @param affiliateId
 *            Reference to the affiliate sending the message
 * @param message
 *            The message content from the affiliate
 * @param response
 *            The response from support team
 * @param status
 *            Current status of the message
 * @param respondedAt
 *            When the support team responded
 * @param createdAt
 *            Record creation timestamp
 * @param updatedAt
 *            Record last update timestamp
 */
public class AffiliateSupportMessage {

 private UUID id;
	private UUID affiliateId;
	private String message;
	private String response;
	private SupportMessageStatus status;
	private LocalDateTime respondedAt;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public AffiliateSupportMessage() {}

	public AffiliateSupportMessage(UUID id, UUID affiliateId, String message, String response,
			SupportMessageStatus status, LocalDateTime respondedAt,
			LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id; this.affiliateId = affiliateId; this.message = message;
		this.response = response; this.status = status; this.respondedAt = respondedAt;
		this.createdAt = createdAt; this.updatedAt = updatedAt;
	}

	public static AffiliateSupportMessageBuilder builder() { return new AffiliateSupportMessageBuilder(); }

	public static class AffiliateSupportMessageBuilder {
		private UUID id;
		private UUID affiliateId;
		private String message;
		private String response;
		private SupportMessageStatus status;
		private LocalDateTime respondedAt;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public AffiliateSupportMessageBuilder id(UUID id) { this.id = id; return this; }
		public AffiliateSupportMessageBuilder affiliateId(UUID affiliateId) { this.affiliateId = affiliateId; return this; }
		public AffiliateSupportMessageBuilder message(String message) { this.message = message; return this; }
		public AffiliateSupportMessageBuilder response(String response) { this.response = response; return this; }
		public AffiliateSupportMessageBuilder status(SupportMessageStatus status) { this.status = status; return this; }
		public AffiliateSupportMessageBuilder respondedAt(LocalDateTime respondedAt) { this.respondedAt = respondedAt; return this; }
		public AffiliateSupportMessageBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
		public AffiliateSupportMessageBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

		public AffiliateSupportMessage build() {
			return new AffiliateSupportMessage(id, affiliateId, message, response, status, respondedAt, createdAt, updatedAt);
		}
	}

	public UUID getId() { return id; }
	public void setId(UUID id) { this.id = id; }
	public UUID getAffiliateId() { return affiliateId; }
	public void setAffiliateId(UUID affiliateId) { this.affiliateId = affiliateId; }
	public String getMessage() { return message; }
	public void setMessage(String message) { this.message = message; }
	public String getResponse() { return response; }
	public void setResponse(String response) { this.response = response; }
	public SupportMessageStatus getStatus() { return status; }
	public void setStatus(SupportMessageStatus status) { this.status = status; }
	public LocalDateTime getRespondedAt() { return respondedAt; }
	public void setRespondedAt(LocalDateTime respondedAt) { this.respondedAt = respondedAt; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

	/** Enum representing the possible statuses of a support message. */
	public enum SupportMessageStatus {
		/** Message is awaiting a response from support team. */
		PENDING,

		/** Message has been answered by support team. */
		ANSWERED,

		/** Message thread is closed, no further responses needed. */
		CLOSED
	}

	/**
	 * Validates if the message content is valid.
	 *
	 * @param messageContent
	 *            The message content to validate
	 * @return true if the message is not null and not blank
	 */
	public static boolean isValidMessage(String messageContent) {
		return messageContent != null && !messageContent.isBlank();
	}

	/**
	 * Checks if the message can be answered. A message can only be answered if it's
	 * in PENDING status.
	 *
	 * @return true if the message can be answered
	 */
	public boolean canBeAnswered() {
		return status == SupportMessageStatus.PENDING;
	}

	/**
	 * Checks if the message can be closed. A message can be closed if it's PENDING
	 * or ANSWERED.
	 *
	 * @return true if the message can be closed
	 */
	public boolean canBeClosed() {
		return status == SupportMessageStatus.PENDING || status == SupportMessageStatus.ANSWERED;
	}

	/**
	 * Checks if the message has been responded to.
	 *
	 * @return true if there is a response and respondedAt is set
	 */
	public boolean hasResponse() {
		return response != null && !response.isBlank() && respondedAt != null;
	}
}
