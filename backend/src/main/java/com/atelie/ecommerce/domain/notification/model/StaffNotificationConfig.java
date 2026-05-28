package com.atelie.ecommerce.domain.notification.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class StaffNotificationConfig {
	private UUID id;
	private UUID userId;
	private StaffNotificationType eventType;
	private boolean enabled;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public StaffNotificationConfig() {
	}

	public StaffNotificationConfig(UUID id, UUID userId, StaffNotificationType eventType, boolean enabled,
			LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id;
		this.userId = userId;
		this.eventType = eventType;
		this.enabled = enabled;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getUserId() {
		return userId;
	}

	public void setUserId(UUID userId) {
		this.userId = userId;
	}

	public StaffNotificationType getEventType() {
		return eventType;
	}

	public void setEventType(StaffNotificationType eventType) {
		this.eventType = eventType;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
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

	public static StaffNotificationConfigBuilder builder() {
		return new StaffNotificationConfigBuilder();
	}

	public static class StaffNotificationConfigBuilder {
		private UUID id;
		private UUID userId;
		private StaffNotificationType eventType;
		private boolean enabled;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public StaffNotificationConfigBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public StaffNotificationConfigBuilder userId(UUID userId) {
			this.userId = userId;
			return this;
		}

		public StaffNotificationConfigBuilder eventType(StaffNotificationType eventType) {
			this.eventType = eventType;
			return this;
		}

		public StaffNotificationConfigBuilder enabled(boolean enabled) {
			this.enabled = enabled;
			return this;
		}

		public StaffNotificationConfigBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public StaffNotificationConfigBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public StaffNotificationConfig build() {
			return new StaffNotificationConfig(id, userId, eventType, enabled, createdAt, updatedAt);
		}
	}
}
