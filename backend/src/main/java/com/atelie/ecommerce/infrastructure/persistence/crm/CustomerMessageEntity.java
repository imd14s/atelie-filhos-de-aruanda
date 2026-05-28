package com.atelie.ecommerce.infrastructure.persistence.crm;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "customer_messages")
public class CustomerMessageEntity {

	@Id
	@Column(name = "id")
	private UUID messageId;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private String email;

	@Column(nullable = false)
	private String subject;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String message;

	@Column(columnDefinition = "TEXT")
	private String reply;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "replied_at")
	private LocalDateTime repliedAt;

	private boolean replied;

	public CustomerMessageEntity() {
	}

	@PrePersist
	protected void onCreate() {
		if (messageId == null)
			messageId = UUID.randomUUID();
		if (createdAt == null)
			createdAt = LocalDateTime.now();
	}

	public UUID getMessageId() {
		return messageId;
	}

	public void setMessageId(UUID messageId) {
		this.messageId = messageId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getSubject() {
		return subject;
	}

	public void setSubject(String subject) {
		this.subject = subject;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public String getReply() {
		return reply;
	}

	public void setReply(String reply) {
		this.reply = reply;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getRepliedAt() {
		return repliedAt;
	}

	public void setRepliedAt(LocalDateTime repliedAt) {
		this.repliedAt = repliedAt;
	}

	public boolean isReplied() {
		return replied;
	}

	public void setReplied(boolean replied) {
		this.replied = replied;
	}

	public void setId(UUID id) {
		this.messageId = id;
	}

	public UUID getId() {
		return messageId;
	}
}
