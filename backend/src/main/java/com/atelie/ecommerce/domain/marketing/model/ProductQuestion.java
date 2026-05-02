package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class ProductQuestion {
	private UUID id;
	private UUID productId;
	private UUID userId;
	private String userName;
	private String question;
	private String answer;
	private String status;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public ProductQuestion() {
	}

	public ProductQuestion(UUID id, UUID productId, UUID userId, String userName, String question, String answer,
			String status, LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id;
		this.productId = productId;
		this.userId = userId;
		this.userName = userName;
		this.question = question;
		this.answer = answer;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
	}

	public UUID getUserId() {
		return userId;
	}

	public void setUserId(UUID userId) {
		this.userId = userId;
	}

	public String getUserName() {
		return userName;
	}

	public void setUserName(String userName) {
		this.userName = userName;
	}

	public String getQuestion() {
		return question;
	}

	public void setQuestion(String question) {
		this.question = question;
	}

	public String getAnswer() {
		return answer;
	}

	public void setAnswer(String answer) {
		this.answer = answer;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public static ProductQuestionBuilder builder() {
		return new ProductQuestionBuilder();
	}

	public static class ProductQuestionBuilder {
		private UUID id;
		private UUID productId;
		private UUID userId;
		private String userName;
		private String question;
		private String answer;
		private String status;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public ProductQuestionBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public ProductQuestionBuilder productId(UUID productId) {
			this.productId = productId;
			return this;
		}

		public ProductQuestionBuilder userId(UUID userId) {
			this.userId = userId;
			return this;
		}

		public ProductQuestionBuilder userName(String userName) {
			this.userName = userName;
			return this;
		}

		public ProductQuestionBuilder question(String question) {
			this.question = question;
			return this;
		}

		public ProductQuestionBuilder answer(String answer) {
			this.answer = answer;
			return this;
		}

		public ProductQuestionBuilder status(String status) {
			this.status = status;
			return this;
		}

		public ProductQuestionBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public ProductQuestionBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public ProductQuestion build() {
			return new ProductQuestion(id, productId, userId, userName, question, answer, status, createdAt, updatedAt);
		}
	}
}
