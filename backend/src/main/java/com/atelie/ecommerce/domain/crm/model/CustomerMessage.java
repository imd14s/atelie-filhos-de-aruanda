package com.atelie.ecommerce.domain.crm.model;

import java.time.LocalDateTime;

public class CustomerMessage {
	private String messageId;
	private String name;
	private String email;
	private String subject;
	private String message;
	private String reply;
	private LocalDateTime createdAt;
	private LocalDateTime repliedAt;
	private boolean replied;

	public CustomerMessage() {
	}

	public CustomerMessage(String messageId, String name, String email, String subject, String message, String reply,
			LocalDateTime createdAt, LocalDateTime repliedAt, boolean replied) {
		this.messageId = messageId;
		this.name = name;
		this.email = email;
		this.subject = subject;
		this.message = message;
		this.reply = reply;
		this.createdAt = createdAt;
		this.repliedAt = repliedAt;
		this.replied = replied;
	}

	public String getMessageId() {
		return messageId;
	}

	public void setMessageId(String messageId) {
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

	// Compatibility getters/setters for legacy code
	public String getId() {
		return this.messageId;
	}

	public void setId(String identifier) {
		this.messageId = identifier;
	}

	public static CustomerMessageBuilder builder() {
		return new CustomerMessageBuilder();
	}

	public static class CustomerMessageBuilder {
		private String messageId;
		private String name;
		private String email;
		private String subject;
		private String message;
		private String reply;
		private LocalDateTime createdAt;
		private LocalDateTime repliedAt;
		private boolean replied;

		public CustomerMessageBuilder messageId(String messageId) {
			this.messageId = messageId;
			return this;
		}

		public CustomerMessageBuilder id(String id) {
			this.messageId = id;
			return this;
		}

		public CustomerMessageBuilder name(String name) {
			this.name = name;
			return this;
		}

		public CustomerMessageBuilder email(String email) {
			this.email = email;
			return this;
		}

		public CustomerMessageBuilder subject(String subject) {
			this.subject = subject;
			return this;
		}

		public CustomerMessageBuilder message(String message) {
			this.message = message;
			return this;
		}

		public CustomerMessageBuilder reply(String reply) {
			this.reply = reply;
			return this;
		}

		public CustomerMessageBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public CustomerMessageBuilder repliedAt(LocalDateTime repliedAt) {
			this.repliedAt = repliedAt;
			return this;
		}

		public CustomerMessageBuilder replied(boolean replied) {
			this.replied = replied;
			return this;
		}

		public CustomerMessage build() {
			return new CustomerMessage(messageId, name, email, subject, message, reply, createdAt, repliedAt, replied);
		}
	}
}
