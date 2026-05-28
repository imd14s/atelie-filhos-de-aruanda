package com.atelie.ecommerce.infrastructure.persistence.analytics.entity;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Entity
@Table(name = "analytics_events")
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
	private ProductVariantEntity variant;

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

	public AnalyticsEventEntity() {
	}

	public AnalyticsEventEntity(UUID eventId, String eventType, ProductEntity product, ProductVariantEntity variant,
			UserEntity user, String sessionId, String deviceType, String browser, String country, String state,
			String city, Map<String, Object> metadata, LocalDateTime createdAt) {
		this.eventId = eventId;
		this.eventType = eventType;
		this.product = product;
		this.variant = variant;
		this.user = user;
		this.sessionId = sessionId;
		this.deviceType = deviceType;
		this.browser = browser;
		this.country = country;
		this.state = state;
		this.city = city;
		this.metadata = metadata;
		this.createdAt = createdAt;
	}

	@PrePersist
	protected void onCreate() {
		if (eventId == null) {
			eventId = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
	}

	public UUID getEventId() {
		return eventId;
	}

	public void setEventId(UUID eventId) {
		this.eventId = eventId;
	}

	public String getEventType() {
		return eventType;
	}

	public void setEventType(String eventType) {
		this.eventType = eventType;
	}

	public ProductEntity getProduct() {
		return product;
	}

	public void setProduct(ProductEntity product) {
		this.product = product;
	}

	public ProductVariantEntity getVariant() {
		return variant;
	}

	public void setVariant(ProductVariantEntity variant) {
		this.variant = variant;
	}

	public UserEntity getUser() {
		return user;
	}

	public void setUser(UserEntity user) {
		this.user = user;
	}

	public String getSessionId() {
		return sessionId;
	}

	public void setSessionId(String sessionId) {
		this.sessionId = sessionId;
	}

	public String getDeviceType() {
		return deviceType;
	}

	public void setDeviceType(String deviceType) {
		this.deviceType = deviceType;
	}

	public String getBrowser() {
		return browser;
	}

	public void setBrowser(String browser) {
		this.browser = browser;
	}

	public String getCountry() {
		return country;
	}

	public void setCountry(String country) {
		this.country = country;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public Map<String, Object> getMetadata() {
		return metadata;
	}

	public void setMetadata(Map<String, Object> metadata) {
		this.metadata = metadata;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	@Override
	public String toString() {
		return "AnalyticsEventEntity{" + "eventId=" + eventId + ", eventType='" + eventType + '\'' + ", sessionId='"
				+ sessionId + '\'' + ", deviceType='" + deviceType + '\'' + ", browser='" + browser + '\'' + ", country='"
				+ country + '\'' + ", state='" + state + '\'' + ", city='" + city + '\'' + ", metadata=" + metadata
				+ ", createdAt=" + createdAt + '}';
	}

	public static AnalyticsEventEntityBuilder builder() {
		return new AnalyticsEventEntityBuilder();
	}

	public static class AnalyticsEventEntityBuilder {
		private UUID eventId;
		private String eventType;
		private ProductEntity product;
		private ProductVariantEntity variant;
		private UserEntity user;
		private String sessionId;
		private String deviceType;
		private String browser;
		private String country;
		private String state;
		private String city;
		private Map<String, Object> metadata;
		private LocalDateTime createdAt;

		public AnalyticsEventEntityBuilder eventId(UUID eventId) {
			this.eventId = eventId;
			return this;
		}

		public AnalyticsEventEntityBuilder eventType(String eventType) {
			this.eventType = eventType;
			return this;
		}

		public AnalyticsEventEntityBuilder product(ProductEntity product) {
			this.product = product;
			return this;
		}

		public AnalyticsEventEntityBuilder variant(ProductVariantEntity variant) {
			this.variant = variant;
			return this;
		}

		public AnalyticsEventEntityBuilder user(UserEntity user) {
			this.user = user;
			return this;
		}

		public AnalyticsEventEntityBuilder sessionId(String sessionId) {
			this.sessionId = sessionId;
			return this;
		}

		public AnalyticsEventEntityBuilder deviceType(String deviceType) {
			this.deviceType = deviceType;
			return this;
		}

		public AnalyticsEventEntityBuilder browser(String browser) {
			this.browser = browser;
			return this;
		}

		public AnalyticsEventEntityBuilder country(String country) {
			this.country = country;
			return this;
		}

		public AnalyticsEventEntityBuilder state(String state) {
			this.state = state;
			return this;
		}

		public AnalyticsEventEntityBuilder city(String city) {
			this.city = city;
			return this;
		}

		public AnalyticsEventEntityBuilder metadata(Map<String, Object> metadata) {
			this.metadata = metadata;
			return this;
		}

		public AnalyticsEventEntityBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public AnalyticsEventEntity build() {
			return new AnalyticsEventEntity(eventId, eventType, product, variant, user, sessionId, deviceType, browser,
					country, state, city, metadata, createdAt);
		}
	}
}
