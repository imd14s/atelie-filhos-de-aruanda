package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AbandonedCartConfig {

 private UUID id;
	private Boolean enabled;
	@Builder.Default
	private List<CartTrigger> triggers = new ArrayList<>();
	private CartMetadata metadata;
	private LocalDateTime updatedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public List<CartTrigger> getTriggers() { return triggers; }
    public void setTriggers(List<CartTrigger> triggers) { this.triggers = triggers; }
    public CartMetadata getMetadata() { return metadata; }
    public void setMetadata(CartMetadata metadata) { this.metadata = metadata; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static class AbandonedCartConfigBuilder {
        private UUID id;
        private Boolean enabled;
        private List<CartTrigger> triggers = new ArrayList<>();
        private CartMetadata metadata;
        private LocalDateTime updatedAt;

        public AbandonedCartConfigBuilder id(UUID id) { this.id = id; return this; }
        public AbandonedCartConfigBuilder enabled(Boolean enabled) { this.enabled = enabled; return this; }
        public AbandonedCartConfigBuilder triggers(List<CartTrigger> triggers) { this.triggers = triggers; return this; }
        public AbandonedCartConfigBuilder metadata(CartMetadata metadata) { this.metadata = metadata; return this; }
        public AbandonedCartConfigBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public AbandonedCartConfig build() {
            AbandonedCartConfig config = new AbandonedCartConfig();
            config.setId(id);
            config.setEnabled(enabled);
            config.setTriggers(triggers);
            config.setMetadata(metadata);
            config.setUpdatedAt(updatedAt);
            return config;
        }
    }

    public static AbandonedCartConfigBuilder builder() {
        return new AbandonedCartConfigBuilder();
    }
}
