package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailQueue {
	private UUID queueId;

	public UUID getId() {
		return queueId;
	}

	public void setId(UUID id) {
		this.queueId = id;
	}
	private String recipient;
	private String subject;
	private String content;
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

	public enum EmailPriority {
		LOW, MEDIUM, HIGH
	}

	public enum EmailStatus {
		PENDING, PROCESSING, SENT, FAILED, CANCELLED
	}
}
