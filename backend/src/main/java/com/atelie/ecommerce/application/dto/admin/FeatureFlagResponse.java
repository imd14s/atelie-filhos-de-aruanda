package com.atelie.ecommerce.application.dto.admin;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

import com.atelie.ecommerce.domain.feature.model.FeatureFlag;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class FeatureFlagResponse {
@JsonProperty("id")
private UUID identifier;
private String flagKey;
	private boolean enabled;
	private String valueJson;
	private LocalDateTime updatedAt;

public static FeatureFlagResponse fromModel(FeatureFlag flag) {
if (flag == null)
return null;
return FeatureFlagResponse.builder().identifier(flag.getId()).flagKey(flag.getFlagKey()).enabled(flag.isEnabled())
.valueJson(flag.getValueJson()).updatedAt(flag.getUpdatedAt()).build();
}
}
