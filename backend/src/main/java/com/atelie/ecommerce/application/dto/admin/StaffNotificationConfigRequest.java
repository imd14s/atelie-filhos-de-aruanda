package com.atelie.ecommerce.application.dto.admin;

import jakarta.validation.constraints.NotBlank;

/** DTO para atualização de configuração de notificação interna. */
public class StaffNotificationConfigRequest {

	@NotBlank(message = "O tipo de evento é obrigatório")
	private String eventType;

	private boolean enabled;

	public StaffNotificationConfigRequest() {
	}

	public StaffNotificationConfigRequest(String eventType, boolean enabled) {
		this.eventType = eventType;
		this.enabled = enabled;
	}

	public String getEventType() {
		return eventType;
	}

	public void setEventType(String eventType) {
		this.eventType = eventType;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public static StaffNotificationConfigRequestBuilder builder() {
		return new StaffNotificationConfigRequestBuilder();
	}

	public static class StaffNotificationConfigRequestBuilder {
		private String eventType;
		private boolean enabled;

		public StaffNotificationConfigRequestBuilder eventType(String eventType) {
			this.eventType = eventType;
			return this;
		}

		public StaffNotificationConfigRequestBuilder enabled(boolean enabled) {
			this.enabled = enabled;
			return this;
		}

		public StaffNotificationConfigRequest build() {
			return new StaffNotificationConfigRequest(eventType, enabled);
		}
	}
}
