package com.atelie.ecommerce.infrastructure.persistence.config;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
@Table(name = "system_config")
public class SystemConfigEntity {

	@Id
	@Column(name = "config_key")
	@JsonProperty("configKey")
	private String configKey;

	@Column(name = "config_value")
	private String configValue;

	@Column(name = "config_json")
	private String configJson;

	public SystemConfigEntity() {
	}

	public SystemConfigEntity(String configKey, String configValue, String configJson) {
		this.configKey = configKey;
		this.configValue = configValue;
		this.configJson = configJson;
	}

	public String getConfigKey() {
		return configKey;
	}

	public void setConfigKey(String configKey) {
		this.configKey = configKey;
	}

	public String getConfigValue() {
		return configValue;
	}

	public void setConfigValue(String configValue) {
		this.configValue = configValue;
	}

	public String getConfigJson() {
		return configJson;
	}

	public void setConfigJson(String configJson) {
		this.configJson = configJson;
	}

	public static SystemConfigEntityBuilder builder() {
		return new SystemConfigEntityBuilder();
	}

	public static class SystemConfigEntityBuilder {
		private String configKey;
		private String configValue;
		private String configJson;

		public SystemConfigEntityBuilder configKey(String configKey) {
			this.configKey = configKey;
			return this;
		}

		public SystemConfigEntityBuilder configValue(String configValue) {
			this.configValue = configValue;
			return this;
		}

		public SystemConfigEntityBuilder configJson(String configJson) {
			this.configJson = configJson;
			return this;
		}

		public SystemConfigEntity build() {
			return new SystemConfigEntity(configKey, configValue, configJson);
		}
	}
}
