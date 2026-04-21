package com.atelie.ecommerce.api.config;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import org.springframework.stereotype.Component;




@Component
@Deprecated(forRemoval = true)
public class DynamicConfigServiceLegacyWrapper {

    private final DynamicConfigService delegate;

    public DynamicConfigServiceLegacyWrapper(DynamicConfigService delegate) {
        this.delegate = delegate;
    }

    public String getString(String key) {
        return delegate.getString(key);
    }

    public String requireString(String key) {
        return delegate.requireString(key);
    }

    public boolean requireBoolean(String key) {
        return delegate.requireBoolean(key);
    }

    public boolean containsKey(String key) {
        return delegate.containsKey(key);
    }

    public void refresh() {
        delegate.refresh();
    }

    public String getValue(String key, String defaultValue) {
        return delegate.get(key, defaultValue);
    }

    public long getLong(String key, long defaultValue) {
        return delegate.getLong(key, defaultValue);
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return delegate.getBoolean(key, defaultValue);
    }

    @SuppressWarnings("unchecked")
    public <K, V> java.util.Map<K, V> getMap(String key, java.util.Map<K, V> defaultValue) {
        return delegate.getMap(key, defaultValue);
    }
}