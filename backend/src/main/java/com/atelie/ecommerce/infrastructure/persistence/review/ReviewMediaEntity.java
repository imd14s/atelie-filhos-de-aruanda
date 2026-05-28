package com.atelie.ecommerce.infrastructure.persistence.review;

import java.util.UUID;

import lombok.Data;

import jakarta.persistence.*;

@Entity
@Table(name = "review_media")
@Data
public class ReviewMediaEntity {

@Id
@Column(name = "id")
private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id")
    private ReviewEntity review;

    @Column(name = "url")
    private String mediaUrl;

	private String type; // IMAGE, VIDEO

	@PrePersist
	protected void onCreate() {
		if (id == null)
			id = UUID.randomUUID();
	}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public ReviewEntity getReview() { return review; }
    public void setReview(ReviewEntity review) { this.review = review; }
    public String getMediaUrl() { return mediaUrl; }
    public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}
