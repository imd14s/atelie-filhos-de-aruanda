package com.atelie.ecommerce.domain.catalog.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class Review {
	public Review(UUID id, UUID productId, UUID userId, UUID orderId, String userName, String userPhotoUrl, int rating, String comment, List<String> mediaUrls, LocalDateTime createdAt, boolean approved, String reply) {
		this.id = id;
		this.productId = productId;
		this.userId = userId;
		this.orderId = orderId;
		this.userName = userName;
		this.userPhotoUrl = userPhotoUrl;
		this.rating = rating;
		this.comment = comment;
		this.mediaUrls = mediaUrls;
		this.createdAt = createdAt;
		this.approved = approved;
		this.reply = reply;
	}

	public static class ReviewBuilder {
		private UUID id;
		private UUID productId;
		private UUID userId;
		private UUID orderId;
		private String userName;
		private String userPhotoUrl;
		private int rating;
		private String comment;
		private List<String> mediaUrls;
		private LocalDateTime createdAt;
		private boolean approved;
		private String reply;

		public ReviewBuilder id(UUID id) { this.id = id; return this; }
		public ReviewBuilder productId(UUID productId) { this.productId = productId; return this; }
		public ReviewBuilder userId(UUID userId) { this.userId = userId; return this; }
		public ReviewBuilder orderId(UUID orderId) { this.orderId = orderId; return this; }
		public ReviewBuilder userName(String userName) { this.userName = userName; return this; }
		public ReviewBuilder userPhotoUrl(String userPhotoUrl) { this.userPhotoUrl = userPhotoUrl; return this; }
		public ReviewBuilder rating(int rating) { this.rating = rating; return this; }
		public ReviewBuilder comment(String comment) { this.comment = comment; return this; }
		public ReviewBuilder mediaUrls(List<String> mediaUrls) { this.mediaUrls = mediaUrls; return this; }
		public ReviewBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
		public ReviewBuilder approved(boolean approved) { this.approved = approved; return this; }
		public ReviewBuilder reply(String reply) { this.reply = reply; return this; }

		public Review build() {
			return new Review(id, productId, userId, orderId, userName, userPhotoUrl, rating, comment, mediaUrls, createdAt, approved, reply);
		}
	}

	public static ReviewBuilder builder() {
		return new ReviewBuilder();
	}
	private final UUID id;
	private final UUID productId;
	private final UUID userId;
	private final UUID orderId;
	private final String userName;
	private final String userPhotoUrl;
	private final int rating;
	private final String comment;
	private final List<String> mediaUrls;
	private final LocalDateTime createdAt;
	private final boolean approved;
	private final String reply;

	public UUID getId() { return id; }
	public UUID getProductId() { return productId; }
	public UUID getUserId() { return userId; }
	public UUID getOrderId() { return orderId; }
	public String getUserName() { return userName; }
	public String getUserPhotoUrl() { return userPhotoUrl; }
	public int getRating() { return rating; }
	public String getComment() { return comment; }
	public List<String> getMediaUrls() { return mediaUrls; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public boolean isApproved() { return approved; }
	public String getReply() { return reply; }

	public Review approve() {
		return Review.builder().id(this.id).productId(this.productId).userId(this.userId)
				.orderId(this.orderId).userName(this.userName).userPhotoUrl(this.userPhotoUrl).rating(this.rating)
				.comment(this.comment).mediaUrls(this.mediaUrls).createdAt(this.createdAt).approved(true)
				.reply(this.reply).build();
	}

	public Review withReply(String reply) {
		return Review.builder().id(this.id).productId(this.productId).userId(this.userId)
				.orderId(this.orderId).userName(this.userName).userPhotoUrl(this.userPhotoUrl).rating(this.rating)
				.comment(this.comment).mediaUrls(this.mediaUrls).createdAt(this.createdAt).approved(true)
				.reply(reply).build();
	}
}
