package com.atelie.ecommerce.api.config;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;

@Component
@Deprecated(forRemoval = true)
public class DynamicConfigServiceLegacyWrapper {

	private final DynamicConfigService delegate;

	public DynamicConfigServiceLegacyWrapper(DynamicConfigService delegate) {
		this.delegate = delegate;
	}

	public String getString(String configKey) {
		return delegate.getString(configKey);
	}

	public String requireString(String configKey) {
		return delegate.requireString(configKey);
	}

	public boolean requireBoolean(String configKey) {
		return delegate.requireBoolean(configKey);
	}

	public boolean containsKey(String configKey) {
		return delegate.containsKey(configKey);
	}

	public void refresh() {
		delegate.refresh();
	}

	public String getValue(String configKey, String defaultValue) {
		return delegate.getValue(configKey, defaultValue);
	}

	public long getLong(String configKey, long defaultValue) {
		return delegate.getLong(configKey, defaultValue);
	}

	public boolean getBoolean(String configKey, boolean defaultValue) {
		return delegate.getBoolean(configKey, defaultValue);
	}

	@SuppressWarnings("unchecked")
	public <K, V> java.util.Map<K, V> getMap(String configKey, java.util.Map<K, V> defaultValue) {
		return delegate.getMap(configKey, defaultValue);
	}
}
