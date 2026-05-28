package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "product_questions")
public class ProductQuestionEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "product_id", nullable = false)
	private ProductEntity product;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String question;

	@Column(columnDefinition = "TEXT")
	private String answer;

	@Column(nullable = false)
	private String status; // PENDING, ANSWERED

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "answered_at")
	private LocalDateTime answeredAt;

	public ProductQuestionEntity() {
	}

	public ProductQuestionEntity(UUID id, UserEntity user, ProductEntity product, String question, String answer,
			String status, LocalDateTime createdAt, LocalDateTime answeredAt) {
		this.id = id;
		this.user = user;
		this.product = product;
		this.question = question;
		this.answer = answer;
		this.status = status;
		this.createdAt = createdAt;
		this.answeredAt = answeredAt;
	}

	@PrePersist
	protected void onCreate() {
		if (id == null)
			id = UUID.randomUUID();
		if (createdAt == null)
			createdAt = LocalDateTime.now();
		if (status == null)
			status = "PENDING";
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UserEntity getUser() {
		return user;
	}

	public void setUser(UserEntity user) {
		this.user = user;
	}

	public ProductEntity getProduct() {
		return product;
	}

	public void setProduct(ProductEntity product) {
		this.product = product;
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

	public LocalDateTime getAnsweredAt() {
		return answeredAt;
	}

	public void setAnsweredAt(LocalDateTime answeredAt) {
		this.answeredAt = answeredAt;
	}

	public static ProductQuestionEntityBuilder builder() {
		return new ProductQuestionEntityBuilder();
	}

	public static class ProductQuestionEntityBuilder {
		private UUID id;
		private UserEntity user;
		private ProductEntity product;
		private String question;
		private String answer;
		private String status;
		private LocalDateTime createdAt;
		private LocalDateTime answeredAt;

		public ProductQuestionEntityBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public ProductQuestionEntityBuilder user(UserEntity user) {
			this.user = user;
			return this;
		}

		public ProductQuestionEntityBuilder product(ProductEntity product) {
			this.product = product;
			return this;
		}

		public ProductQuestionEntityBuilder question(String question) {
			this.question = question;
			return this;
		}

		public ProductQuestionEntityBuilder answer(String answer) {
			this.answer = answer;
			return this;
		}

		public ProductQuestionEntityBuilder status(String status) {
			this.status = status;
			return this;
		}

		public ProductQuestionEntityBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public ProductQuestionEntityBuilder answeredAt(LocalDateTime answeredAt) {
			this.answeredAt = answeredAt;
			return this;
		}

		public ProductQuestionEntity build() {
			return new ProductQuestionEntity(id, user, product, question, answer, status, createdAt, answeredAt);
		}
	}
}
