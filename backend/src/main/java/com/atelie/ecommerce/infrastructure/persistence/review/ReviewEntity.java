package com.atelie.ecommerce.infrastructure.persistence.review;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.Data;

import jakarta.persistence.*;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "reviews")
@Data
public class ReviewEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "product_id")
	private ProductEntity product;

	@Column(name = "order_id")
	private UUID orderId;

	private Integer rating;

	@Column(length = 300)
	private String comment;

	private String status; // PENDING, APPROVED, REJECTED

	@Column(name = "ai_moderation_score")
	private BigDecimal aiModerationScore;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(columnDefinition = "TEXT")
	private String reply;

	@Column(name = "user_name")
	private String userName;

	@Column(name = "user_photo_url")
	private String userPhotoUrl;

	@OneToMany(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<ReviewMediaEntity> media = new ArrayList<>();

	@PrePersist
	protected void onCreate() {
		if (this.id == null)
			this.id = UUID.randomUUID();
		if (createdAt == null)
			createdAt = LocalDateTime.now();
		if (status == null)
			status = "PENDING";
	}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UserEntity getUser() { return user; }
    public void setUser(UserEntity user) { this.user = user; }
    public ProductEntity getProduct() { return product; }
    public void setProduct(ProductEntity product) { this.product = product; }
    public UUID getOrderId() { return orderId; }
    public void setOrderId(UUID orderId) { this.orderId = orderId; }
    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getAiModerationScore() { return aiModerationScore; }
    public void setAiModerationScore(BigDecimal aiModerationScore) { this.aiModerationScore = aiModerationScore; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getUserPhotoUrl() { return userPhotoUrl; }
    public void setUserPhotoUrl(String userPhotoUrl) { this.userPhotoUrl = userPhotoUrl; }
    public List<ReviewMediaEntity> getMedia() { return media; }
    public void setMedia(List<ReviewMediaEntity> media) { this.media = media; }
}
