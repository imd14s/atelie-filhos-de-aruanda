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
    private UUID mediaId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id")
    private ReviewEntity review;

    @Column(name = "url")
    private String mediaUrl;

	private String type; // IMAGE, VIDEO

    @PrePersist
    protected void onCreate() {
        if (mediaId == null)
            mediaId = UUID.randomUUID();
    }
}
