package com.atelie.ecommerce.infrastructure.persistence.analytics.entity;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "analytics_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"product", "user"})
public class AnalyticsEventEntity {

@Id
@Column(name = "id")
private UUID eventId;

	@Column(name = "event_type", nullable = false)
	private String eventType; // VIEW, CART_ADD, PURCHASE, FULLSCREEN, MOUSE_STAY

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "product_id")
	private ProductEntity product;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "variant_id")
	private com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity variant;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	private UserEntity user;

	@Column(name = "session_id")
	private String sessionId;

	@Column(name = "device_type")
	private String deviceType;

	@Column(name = "browser")
	private String browser;

	@Column(name = "country")
	private String country;

	@Column(name = "state")
	private String state;

	@Column(name = "city")
	private String city;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "metadata", columnDefinition = "jsonb")
	private Map<String, Object> metadata;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

@PrePersist
protected void onCreate() {
    if (eventId == null) {
        eventId = UUID.randomUUID();
    }
    if (createdAt == null) {
        createdAt = LocalDateTime.now();
    }
}
}
